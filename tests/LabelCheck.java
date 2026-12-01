package local.branchlabels;

import com.intellij.ide.projectView.PresentationData;
import com.intellij.openapi.vcs.FilePath;
import com.intellij.openapi.vcs.FileStatus;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.testFramework.LightVirtualFile;
import com.intellij.ui.SimpleTextAttributes;
import git4idea.index.GitFileStatus;
import git4idea.repo.GitRepository;

import java.lang.reflect.Proxy;
import java.util.List;
import java.util.Map;

public final class LabelCheck {
    private static void check(boolean pass, String scenario) {
        if (!pass) throw new AssertionError(scenario);
    }

    private static GitRepository repository(VirtualFile root, String branch, String revision) {
        return (GitRepository) Proxy.newProxyInstance(LabelCheck.class.getClassLoader(),
                new Class<?>[]{GitRepository.class}, (proxy, method, args) -> switch (method.getName()) {
                    case "getRoot" -> root;
                    case "getCurrentBranchName" -> branch;
                    case "getCurrentRevision" -> revision;
                    default -> throw new AssertionError(method.getName());
                });
    }

    private static VirtualFile directory(String name, VirtualFile parent) {
        return new LightVirtualFile(name) {
            @Override public boolean isDirectory() { return true; }
            @Override public VirtualFile getParent() { return parent; }
        };
    }

    private static void expect(VirtualFile file, GitRepository repo, GitRepository outer, boolean dirty,
                               String... expectedFragments) {
        var data = new PresentationData();
        BranchLabels.decorateFile(data, file, repo, outer, dirty);
        var actual = data.getColoredText().stream().map(fragment -> fragment.getText()).toList();
        check(actual.equals(List.of(expectedFragments)), file.getName() + " fragments: " + actual);
    }

    private static GitFileStatus indexEntry(char staged, char working) {
        FilePath path = (FilePath) Proxy.newProxyInstance(LabelCheck.class.getClassLoader(),
                new Class<?>[]{FilePath.class}, (proxy, method, args) -> {
                    throw new AssertionError(method.getName());
                });
        return new GitFileStatus(staged, working, path, null);
    }

    public static void main(String[] args) {
        for (FileStatus status : List.of(FileStatus.UNKNOWN, FileStatus.MODIFIED, FileStatus.ADDED,
                FileStatus.MERGED_WITH_CONFLICTS, FileStatus.MERGE, FileStatus.DELETED)) {
            check(BranchLabels.hasUncommittedChanges(status, null), "changed file: " + status.getId());
        }
        for (FileStatus status : List.of(FileStatus.IGNORED, FileStatus.NOT_CHANGED, FileStatus.SUPPRESSED)) {
            check(!BranchLabels.hasUncommittedChanges(status, null), "clean file: " + status.getId());
        }
        for (String pair : List.of("M ", " M", "MM", "A ", "R ", "UU", "??")) {
            check(BranchLabels.hasUncommittedChanges(FileStatus.NOT_CHANGED,
                    indexEntry(pair.charAt(0), pair.charAt(1))), "index or worktree status: " + pair);
        }
        for (String pair : List.of("  ", "!!")) {
            check(!BranchLabels.hasUncommittedChanges(FileStatus.NOT_CHANGED,
                    indexEntry(pair.charAt(0), pair.charAt(1))), "clean or ignored index entry: " + pair);
        }

        List<String> branches = List.of("master", "main", "release", "feature-one", "feature-two");
        long colors = branches.stream().map(BranchColors::forBranch)
                .map(a -> a.getFgColor().getRGB()).distinct().count();
        check(colors == branches.size(), "distinct sample branch colors");
        check(BranchColors.forBranch(new String("feature-one")) == BranchColors.forBranch("feature-one"),
                "same name, same color");
        var file = new LightVirtualFile("Example.go");
        var workspace = directory("workspace", null);
        var root = directory("inventory", workspace);
        var sub = directory("shared", root);
        var subsub = directory("nested", sub);
        var outer = repository(root, "feature-one", "12345678aa");
        var different = repository(sub, "release", "12345678aa");
        var sameName = repository(sub, "feature-one", "12345678bb");
        var nestedSameAsOuter = repository(subsub, "feature-one", "12345678cc");
        var sibling = repository(directory("gateway", workspace), "main", "12345678dd");
        var roots = Map.of(root, outer, sub, different, subsub, nestedSameAsOuter, sibling.getRoot(), sibling);
        check(BranchLabels.outermostRepository(nestedSameAsOuter, roots::get) == outer, "three nested roots");
        check(BranchLabels.outermostRepository(different, roots::get) == outer, "nested root");
        check(BranchLabels.outermostRepository(sibling, roots::get) == sibling, "independent sibling");
        expect(root, outer, outer, false, "inventory", "  [feature-one]");
        expect(sibling.getRoot(), sibling, sibling, false, "gateway", "  [main]");
        expect(directory("src", root), outer, outer, false);
        expect(sub, different, outer, false);
        expect(file, outer, outer, false);
        expect(file, outer, outer, true, "Example.go", " ●");
        expect(file, sameName, outer, false);
        expect(file, sameName, outer, true, "Example.go", " ●");
        expect(file, nestedSameAsOuter, outer, true, "Example.go", " ●");
        expect(file, different, outer, false, "Example.go", "  [release]");
        for (boolean dirty : List.of(false, true)) {
            var data = new PresentationData();
            data.setPresentableText("Example.go");
            data.setLocationString("existing location");
            data.addText("Example.go", SimpleTextAttributes.REGULAR_BOLD_ATTRIBUTES);
            BranchLabels.decorateFile(data, file, different, outer, dirty);
            var fragments = data.getColoredText();
            check(fragments.size() == (dirty ? 3 : 2), "dirty dot only on changed files");
            check(fragments.get(0).getAttributes() == SimpleTextAttributes.REGULAR_BOLD_ATTRIBUTES, "filename styling");
            check(fragments.get(1).getText().equals("  [release]"), "branch position");
            check(fragments.get(1).getAttributes() == BranchColors.forBranch("release"), "branch color");
            if (dirty) {
                check(fragments.get(2).getText().equals(" ●"), "dot after closing bracket");
                check(fragments.get(2).getAttributes() == BranchColors.DIRTY, "dot color");
            }
            check("existing location".equals(data.getLocationString()), "location preserved");
        }
        var detached = repository(root, null, "deadbeef12");
        expect(root, detached, detached, false, "inventory", "  [deadbeef]");
        expect(file, repository(sub, null, "deadbeef12"), detached, false);
        expect(file, repository(sub, null, "deadbeef34"), detached, true, "Example.go", "  [deadbeef]", " ●");
        expect(file, repository(sub, "deadbeef", null), detached, false, "Example.go", "  [deadbeef]");
        expect(file, repository(sub, null, null), outer, true, "Example.go", " ●");
        System.out.println("PASS: top-level, sibling and nested repositories, branch and revision comparison, file status and colors");
    }
}
