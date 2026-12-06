import com.gitui.core.BranchInfo;
import com.gitui.core.ChangedFile;
import com.gitui.core.CommitGraph;
import com.gitui.core.CommitInfo;
import com.gitui.core.DiffUtil;
import com.gitui.core.GitService;
import com.gitui.data.Account;
import com.gitui.data.CryptoUtil;
import com.gitui.data.Db;
import com.gitui.data.LogStore;
import org.eclipse.jgit.api.Git;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;

/**
 * GitService 端到端冒烟测试：提交、分支、合并、标签、推送、克隆、回退、撤销。
 * 使用本地裸仓库作为远程，不依赖网络。
 */
public final class SmokeTest {

    private static int passed;

    public static void main(String[] args) throws Exception {
        Path root = Files.createTempDirectory("gitui-smoke-");
        boolean success = false;
        try {
            run(root);
            success = true;
            System.out.println();
            System.out.println("ALL CHECKS PASSED (" + passed + ")");
        } finally {
            if (success) {
                delete(root);
            } else {
                System.out.println("工作目录保留以便排查：" + root);
            }
        }
    }

    private static void run(Path root) throws Exception {
        Db.init();

        Account guest = new Account();
        guest.setPlatform("本地");
        guest.setUsername("smoke");
        guest.setAuthType(Account.AUTH_GUEST);

        File remoteDir = new File(root.toFile(), "remote.git");
        try (Git ignored = Git.init().setBare(true).setDirectory(remoteDir).call()) {
        }
        check("bare remote created", remoteDir.isDirectory());

        File workDir = new File(root.toFile(), "work");
        GitService service = GitService.init(workDir, guest);
        check("repository initialized", GitService.isRepository(workDir));

        write(workDir, "README.md", "# GitUI Smoke Repo\n\n用于验证核心 Git 操作。\n");
        write(workDir, "src/hello.txt", "hello\n");
        check("untracked files detected", service.status().size() == 2);
        service.stageAll();
        String first = service.commit("初始化项目结构", false);
        check("first commit created", first != null && first.length() == 40);
        check("commit count is 1", service.commitCount() == 1);

        write(workDir, "README.md", "# GitUI Smoke Repo\n\n用于验证核心 Git 操作。\n\n## 功能\n\n- 提交/分支/合并\n");
        service.stageAll();
        String second = service.commit("docs: 补充功能说明", false);
        check("second commit created", second != null);

        String mainBranch = service.currentBranchName();
        check("current branch detected", mainBranch != null && !mainBranch.isEmpty());

        service.createBranch("feature/demo", "HEAD");
        service.checkoutBranch("feature/demo");
        check("branch switched", "feature/demo".equals(service.currentBranchName()));
        write(workDir, "src/feature.txt", "feature module\n");
        service.stageAll();
        String featureCommit = service.commit("feat: 新增示例功能", false);
        check("feature commit created", featureCommit != null);

        service.checkoutBranch(mainBranch);
        write(workDir, "src/main.txt", "main line\n");
        service.stageAll();
        service.commit("chore: 主分支独立提交", false);

        Object mergeStatus = service.merge("feature/demo");
        check("merge successful", mergeStatus != null);
        check("merged feature file exists", new File(workDir, "src/feature.txt").isFile());

        List<CommitInfo> commits = service.log(50, null);
        check("log has at least 5 commits", commits.size() >= 5);
        check("merge commit detected", commits.get(0).isMerge());

        List<CommitGraph.Row> graph = CommitGraph.layout(commits);
        check("graph rows match commits", graph.size() == commits.size());
        check("graph lane count valid", graph.get(0).laneCount >= 2);

        List<ChangedFile> files = service.filesOfCommit(featureCommit);
        check("changed files loaded", !files.isEmpty());
        check("diff loaded", service.diffOfCommitFile(featureCommit, files.get(0).getPath()) != null);

        service.createTag("v1.0.0");
        check("tag created", service.tags().contains("v1.0.0"));

        service.setRemoteUrl(remoteDir.getAbsolutePath());
        String pushed = service.push(false, null);
        check("push succeeded", pushed != null);
        service.fetch(null);
        int[] aheadBehind = service.aheadBehind();
        check("ahead/behind available", aheadBehind[0] == 0 && aheadBehind[1] == 0);
        check("remote branches visible", hasRemoteBranch(service.branches()));

        File cloneDir = new File(root.toFile(), "clone");
        GitService clone = GitService.cloneRepository(remoteDir.getAbsolutePath(), cloneDir, guest, null);
        try {
            check("clone has commits", clone.log(20, null).size() >= 5);
            check("clone work tree populated", new File(cloneDir, "README.md").isFile());
        } finally {
            clone.close();
        }

        String reverted = service.revert(featureCommit);
        check("revert created new commit", reverted != null && !reverted.equals(featureCommit));

        service.deleteBranch("feature/demo", true);
        check("branch deleted", !hasLocalBranch(service.branches(), "feature/demo"));

        service.reset(first, "hard");
        check("hard reset to first commit", service.commitCount() == 1);

        write(workDir, "scratch.txt", "temporary\n");
        check("summary sees changes", service.summary().changes >= 1);
        Files.delete(new File(workDir, "scratch.txt").toPath());

        DiffUtil.DiffResult diff = DiffUtil.diff("a\nb\n", "a\nc\nb\n");
        check("diff additions", diff.additions == 1 && diff.deletions == 0);

        String encrypted = CryptoUtil.encrypt("token-123");
        check("credential round trip", "token-123".equals(CryptoUtil.decrypt(encrypted)));
        String hashed = CryptoUtil.hashSecret("pass-456");
        check("secret hash verified", CryptoUtil.verifySecret("pass-456", hashed));
        check("wrong secret rejected", !CryptoUtil.verifySecret("bad", hashed));

        check("operation logs persisted", LogStore.count() > 0);

        service.close();
    }

    private static void write(File dir, String path, String content) throws Exception {
        File file = new File(dir, path);
        File parent = file.getParentFile();
        if (parent != null && !parent.exists()) {
            parent.mkdirs();
        }
        Files.write(file.toPath(), content.getBytes(StandardCharsets.UTF_8));
    }

    private static boolean hasRemoteBranch(List<BranchInfo> branches) {
        for (BranchInfo branch : branches) {
            if (branch.isRemote()) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasLocalBranch(List<BranchInfo> branches, String name) {
        for (BranchInfo branch : branches) {
            if (!branch.isRemote() && name.equals(branch.getName())) {
                return true;
            }
        }
        return false;
    }

    private static void check(String name, boolean condition) {
        if (!condition) {
            throw new AssertionError("CHECK FAILED: " + name);
        }
        passed++;
        System.out.println("[PASS] " + name);
    }

    private static void delete(Path root) {
        try {
            Files.walk(root)
                    .sorted(Comparator.reverseOrder())
                    .map(Path::toFile)
                    .forEach(File::delete);
        } catch (Exception ignored) {
        }
    }
}
