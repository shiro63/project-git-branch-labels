package local.branchlabels;

import com.intellij.ide.projectView.PresentationData;
import com.intellij.openapi.vcs.FilePath;
import com.intellij.openapi.vcs.FileStatus;
import com.intellij.testFramework.LightVirtualFile;
import com.intellij.ui.SimpleTextAttributes;
import git4idea.index.GitFileStatus;
import git4idea.repo.GitRepository;

import java.lang.reflect.Proxy;
import java.util.List;

public final class LabelCheck {
    private static void check(boolean pass, String scenario) {
        if (!pass) throw new AssertionError(scenario);
    }

    private static GitRepository repository(String branch, String revision) {
        return (GitRepository) Proxy.newProxyInstance(LabelCheck.class.getClassLoader(),
                new Class<?>[]{GitRepository.class}, (proxy, method, args) -> switch (method.getName()) {
                    case "getCurrentBranchName" -> branch;
                    case "getCurrentRevision" -> revision;
                    default -> throw new AssertionError(method.getName());
                });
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
        for (boolean dirty : List.of(false, true)) {
            var data = new PresentationData();
            data.setPresentableText("Example.go");
            data.setLocationString("existing location");
            data.addText("Example.go", SimpleTextAttributes.REGULAR_BOLD_ATTRIBUTES);
            BranchLabels.decorateFile(data, file, repository("feature-one", "0123456789"), dirty);
            var fragments = data.getColoredText();
            check(fragments.size() == (dirty ? 3 : 2), "dirty dot only on changed files");
            check(fragments.get(0).getAttributes() == SimpleTextAttributes.REGULAR_BOLD_ATTRIBUTES, "filename styling");
            check(fragments.get(1).getText().equals("  [feature-one]"), "branch position");
            check(fragments.get(1).getAttributes() == BranchColors.forBranch("feature-one"), "branch color");
            if (dirty) {
                check(fragments.get(2).getText().equals(" ●"), "dot after closing bracket");
                check(fragments.get(2).getAttributes() == BranchColors.DIRTY, "dot color");
            }
            check("existing location".equals(data.getLocationString()), "location preserved");
        }
        var data = new PresentationData();
        BranchLabels.decorateFile(data, file, repository(null, "deadbeef12"), false);
        check(data.getColoredText().get(1).getText().equals("  [deadbeef]"), "detached HEAD");
        System.out.println("PASS: file and index statuses, stable colors, marker order, filename formatting, detached HEAD");
    }
}
