import com.gitui.AppContext;
import com.gitui.core.GitService;
import com.gitui.data.Account;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/** 用 GitUI 自己的 GitService 完成一次真实的提交与上传。参数：仓库目录 token */
public final class UploadWithGitUI {
    public static void main(String[] args) throws Exception {
        File repo = new File(args[0]).getAbsoluteFile();
        String token = args[1];

        Account account = new Account();
        account.setPlatform("GitHub");
        account.setUsername("numiyo");
        account.setAuthType(Account.AUTH_TOKEN);
        account.setPlainSecret(token);
        AppContext.setAccount(account);

        GitService git = GitService.open(repo, account);
        System.out.println("当前分支：" + git.currentBranchDisplay());
        System.out.println("远程地址：" + git.remoteUrl());

        File readme = new File(repo, "README.md");
        String text = new String(Files.readAllBytes(readme.toPath()), StandardCharsets.UTF_8);
        if (!text.contains("github.com/numiyo/GitUI")) {
            text = text.replace("![License](https://img.shields.io/badge/License-MIT-lightgrey)",
                    "![License](https://img.shields.io/badge/License-MIT-lightgrey)\n\n"
                            + "仓库地址：https://github.com/numiyo/GitUI");
            Files.write(readme.toPath(), text.getBytes(StandardCharsets.UTF_8));
            System.out.println("README 已补充仓库地址");
        }

        git.stageAll();
        if (!git.status().isEmpty()) {
            String hash = git.commit("docs: 补充仓库地址", false);
            System.out.println("提交：" + hash.substring(0, 7));
        } else {
            System.out.println("没有需要提交的改动，直接推送");
        }
        boolean force = args.length > 2 && "force".equalsIgnoreCase(args[2]);
        String result = git.push(force, null);
        System.out.println("GitUI 推送结果：" + result);
        git.close();
        System.exit(0);
    }
}
