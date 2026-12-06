import com.gitui.core.GitService;
import com.gitui.data.Account;

import java.io.File;
import java.nio.file.Files;

/** 验证 HTTPS 克隆：JGit 失败时是否自动回退系统 Git + schannel。 */
public final class CloneTest {
    public static void main(String[] args) throws Exception {
        Account account = new Account();
        account.setPlatform("GitHub");
        account.setUsername("numiyo");
        account.setAuthType(Account.AUTH_TOKEN);
        account.setPlainSecret(args[0]);

        File target = new File(Files.createTempDirectory("clonetest").toFile(), "GitUI");
        long start = System.currentTimeMillis();
        try {
            GitService git = GitService.cloneRepository("https://github.com/numiyo/GitUI.git",
                    target, account, null);
            System.out.println("OK 克隆成功，提交数=" + git.commitCount()
                    + "，耗时 " + (System.currentTimeMillis() - start) + " ms");
            System.out.println("分支：" + git.currentBranchDisplay());
            git.close();
        } catch (Exception e) {
            System.out.println("NG " + e.getMessage());
        }
        System.exit(0);
    }
}
