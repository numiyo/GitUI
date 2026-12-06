import com.gitui.core.GitService;
import com.gitui.data.Account;
import com.gitui.data.Db;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/** 用 GitService 走任意平台的真实推送：参数 platform token remote。 */
public final class GHPushTest {
    public static void main(String[] args) throws Exception {
        String platform = args[0];
        String token = args[1];
        String remote = args[2];
        try {
            Db.init();
        } catch (Exception ignored) {
            System.out.println("(数据库被占用，跳过日志)");
        }
        Account account = new Account();
        account.setPlatform(platform);
        account.setUsername("numiyo");
        account.setAuthType(Account.AUTH_TOKEN);
        account.setPlainSecret(token);

        File dir = Files.createTempDirectory("ghpush").toFile();
        GitService git = GitService.init(dir, account);
        Files.write(new File(dir, "README.md").toPath(),
                ("# GitUI 推送验证\n\n" + System.currentTimeMillis() + "\n").getBytes(StandardCharsets.UTF_8));
        git.stageAll();
        git.commit("test: GitUI 推送链路验证", false);
        git.setRemoteUrl(remote);
        try {
            String result = git.push(false, null);
            System.out.println("OK  " + result.replace(token, "***"));
        } catch (Exception e) {
            String message = e.getMessage() == null ? e.toString() : e.getMessage();
            System.out.println("NG  " + message.replace(token, "***").replace('\n', ' '));
        }
        System.exit(0);
    }
}
