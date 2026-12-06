import com.gitui.core.GitService;
import com.gitui.data.Account;
import com.gitui.data.Db;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/** 用本机 SSH 私钥走 GitService 推送：参数 remote [passphrase]。 */
public final class SshPushTest {
    public static void main(String[] args) throws Exception {
        String remote = args[0];
        String passphrase = args.length > 1 ? args[1] : "";
        try {
            Db.init();
        } catch (Exception ignored) {
        }
        Account account = new Account();
        account.setPlatform("Gitee");
        account.setUsername("numiyo");
        account.setAuthType(Account.AUTH_SSH);
        account.setSshKeyPath(System.getProperty("user.home") + "\\.ssh\\id_rsa");
        account.setPassphrase(passphrase);

        System.out.println("凭据探测：" + com.gitui.core.CredentialProbe.check(account));
        File dir = Files.createTempDirectory("sshpush").toFile();
        GitService git = GitService.init(dir, account);
        Files.write(new File(dir, "README.md").toPath(),
                ("# SSH 推送验证\n\n" + System.currentTimeMillis() + "\n").getBytes(StandardCharsets.UTF_8));
        git.stageAll();
        git.commit("test: SSH 推送链路验证", false);
        git.setRemoteUrl(remote);
        long start = System.currentTimeMillis();
        try {
            String result = git.push(true, null);
            System.out.println("OK  " + result);
        } catch (Exception e) {
            String message = e.getMessage() == null ? e.toString() : e.getMessage();
            System.out.println("NG  " + message.replace('\n', ' '));
        }
        System.out.println("耗时 " + (System.currentTimeMillis() - start) + " ms");
        System.exit(0);
    }
}
