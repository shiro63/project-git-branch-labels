package local.branchlabels;

import com.intellij.dvcs.repo.VcsRepositoryMappingListener;
import com.intellij.ide.projectView.ProjectView;
import com.intellij.openapi.project.Project;
import com.intellij.util.ui.update.MergingUpdateQueue;
import com.intellij.util.ui.update.Update;
import git4idea.repo.GitRepository;
import git4idea.repo.GitRepositoryChangeListener;
import org.jetbrains.annotations.NotNull;

public final class BranchRefresh implements GitRepositoryChangeListener, VcsRepositoryMappingListener {
    private final Project project;
    private final MergingUpdateQueue queue;

    public BranchRefresh(Project project) {
        this.project = project;
        this.queue = new MergingUpdateQueue("Local Git branch labels", 200, true, null, project);
    }

    @Override
    public void repositoryChanged(@NotNull GitRepository repository) {
        refresh();
    }

    @Override
    public void mappingChanged() {
        refresh();
    }

    private void refresh() {
        queue.queue(Update.create(this, () -> {
            if (!project.isDisposed()) {
                ProjectView.getInstance(project).refresh();
            }
        }));
    }
}
