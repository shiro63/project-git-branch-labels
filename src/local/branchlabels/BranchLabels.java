package local.branchlabels;

import com.intellij.ide.projectView.PresentationData;
import com.intellij.ide.projectView.ProjectViewNode;
import com.intellij.ide.projectView.ProjectViewNodeDecorator;
import com.intellij.openapi.project.DumbAware;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.vcs.FileStatus;
import com.intellij.openapi.vcs.FileStatusManager;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.psi.PsiFileSystemItem;
import com.intellij.ui.SimpleTextAttributes;
import git4idea.index.GitFileStatus;
import git4idea.index.GitStageManagerKt;
import git4idea.index.GitStageTracker;
import git4idea.index.GitStageTrackerKt;
import git4idea.repo.GitRepository;
import git4idea.repo.GitRepositoryManager;
import org.jetbrains.annotations.NotNull;

public final class BranchLabels implements ProjectViewNodeDecorator, DumbAware {
    @Override
    public void decorate(@NotNull ProjectViewNode<?> node, @NotNull PresentationData presentation) {
        // A Go type or method may have a containing file too. Only label file system rows.
        Object value = node.getValue();
        VirtualFile file;
        if (value instanceof PsiFileSystemItem item) {
            file = item.getVirtualFile();
        } else if (value instanceof VirtualFile virtualFile) {
            file = virtualFile;
        } else {
            return;
        }
        Project project = node.getProject();
        if (project == null || project.isDisposed() || file == null || !file.isInLocalFileSystem()) {
            return;
        }

        GitRepository repository = GitRepositoryManager.getInstance(project).getRepositoryForFileQuick(file);
        if (repository == null || (file.isDirectory() && !file.equals(repository.getRoot()))) {
            return;
        }
        boolean dirty = false;
        if (!file.isDirectory()) {
            FileStatus status = FileStatusManager.getInstance(project).getStatus(file);
            GitStageTracker index = project.getServiceIfCreated(GitStageTracker.class);
            GitFileStatus staged = index != null && GitStageManagerKt.isStagingAreaAvailable(project)
                    ? GitStageTrackerKt.status(index, repository.getRoot(), file) : null;
            dirty = hasUncommittedChanges(status, staged);
        }
        decorateFile(presentation, file, repository, dirty);
    }

    static boolean hasUncommittedChanges(FileStatus status, GitFileStatus staged) {
        if (status == FileStatus.IGNORED || (staged != null && staged.isIgnored())) {
            return false;
        }
        return (staged != null && !staged.isNotChanged())
                || status == FileStatus.MODIFIED || status == FileStatus.ADDED
                || status == FileStatus.UNKNOWN || status == FileStatus.DELETED
                || status == FileStatus.DELETED_FROM_FS || status == FileStatus.MERGE
                || status == FileStatus.MERGED_WITH_CONFLICTS || status == FileStatus.MERGED_WITH_BOTH_CONFLICTS
                || status == FileStatus.MERGED_WITH_PROPERTY_CONFLICTS;
    }

    static void decorateFile(PresentationData presentation, VirtualFile file, GitRepository repository, boolean dirty) {
        String label = repository.getCurrentBranchName();
        boolean detached = label == null;
        if (detached) {
            String revision = repository.getCurrentRevision();
            if (revision == null || revision.isEmpty()) {
                return;
            }
            label = revision.substring(0, Math.min(8, revision.length()));
        }

        if (presentation.getColoredText().isEmpty()) {
            String name = presentation.getPresentableText();
            presentation.addText(name != null ? name : file.getName(), SimpleTextAttributes.REGULAR_ATTRIBUTES);
        }
        SimpleTextAttributes color = detached ? SimpleTextAttributes.GRAYED_ATTRIBUTES : BranchColors.forBranch(label);
        presentation.addText("  [" + label + "]", color);
        if (dirty) {
            presentation.addText(" ●", BranchColors.DIRTY);
        }
    }
}
