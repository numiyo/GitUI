import com.gitui.core.HttpJson;
import com.gitui.core.RemoteRepoApi;
import com.gitui.data.Account;

import java.util.LinkedHashMap;
import java.util.Map;

/** 验证建仓：README 里的 TLS 问题修复后，创建 + 删除都要走通。 */
public final class CreateRepoSelfTest {
    public static void main(String[] args) {
        Account account = new Account();
        account.setPlatform("GitHub");
        account.setUsername("numiyo");
        account.setAuthType(Account.AUTH_TOKEN);
        account.setPlainSecret(args[0]);
        String name = "gitui-tls-selftest-" + (System.currentTimeMillis() % 10000);
        try {
            String url = RemoteRepoApi.ensure(account, name, true);
            System.out.println("创建成功：" + url);
            Map<String, String> headers = new LinkedHashMap<>();
            headers.put("Authorization", "token " + args[0]);
            HttpJson.Response del = HttpJson.call("DELETE",
                    "https://api.github.com/repos/numiyo/" + name, headers, null);
            System.out.println("清理测试仓库 HTTP " + del.status);
        } catch (Exception e) {
            System.out.println("失败：" + e.getMessage());
        }
        System.exit(0);
    }
}
