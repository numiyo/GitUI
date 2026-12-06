package com.gitui.core;

import com.gitui.data.Account;
import com.gitui.data.CryptoUtil;
import org.eclipse.jgit.api.AddCommand;
import org.eclipse.jgit.api.CloneCommand;
import org.eclipse.jgit.api.CommitCommand;
import org.eclipse.jgit.api.FetchCommand;
import org.eclipse.jgit.api.Git;
import org.eclipse.jgit.api.ListBranchCommand;
import org.eclipse.jgit.api.MergeCommand;
import org.eclipse.jgit.api.MergeResult;
import org.eclipse.jgit.api.PullCommand;
import org.eclipse.jgit.api.PullResult;
import org.eclipse.jgit.api.PushCommand;
import org.eclipse.jgit.api.errors.RefNotFoundException;
import org.eclipse.jgit.api.ResetCommand;
import org.eclipse.jgit.api.TransportCommand;
import org.eclipse.jgit.diff.DiffEntry;
import org.eclipse.jgit.diff.DiffFormatter;
import org.eclipse.jgit.diff.Edit;
import org.eclipse.jgit.diff.RawTextComparator;
import org.eclipse.jgit.dircache.DirCache;
import org.eclipse.jgit.dircache.DirCacheEntry;
import org.eclipse.jgit.patch.FileHeader;
import org.eclipse.jgit.lib.AbbreviatedObjectId;
import org.eclipse.jgit.lib.Constants;
import org.eclipse.jgit.lib.FileMode;
import org.eclipse.jgit.lib.ObjectId;
import org.eclipse.jgit.lib.ObjectLoader;
import org.eclipse.jgit.lib.ObjectReader;
import org.eclipse.jgit.lib.PersonIdent;
import org.eclipse.jgit.lib.ProgressMonitor;
import org.eclipse.jgit.lib.Ref;
import org.eclipse.jgit.lib.RefUpdate;
import org.eclipse.jgit.lib.Repository;
import org.eclipse.jgit.lib.StoredConfig;
import org.eclipse.jgit.revwalk.RevCommit;
import org.eclipse.jgit.revwalk.RevSort;
import org.eclipse.jgit.revwalk.RevWalk;
import org.eclipse.jgit.storage.file.FileRepositoryBuilder;
import org.eclipse.jgit.transport.CredentialsProvider;
import org.eclipse.jgit.transport.PushResult;
import org.eclipse.jgit.transport.RefSpec;
import org.eclipse.jgit.transport.RemoteRefUpdate;
import org.eclipse.jgit.transport.UsernamePasswordCredentialsProvider;
import org.eclipse.jgit.treewalk.CanonicalTreeParser;
import org.eclipse.jgit.treewalk.EmptyTreeIterator;
import org.eclipse.jgit.treewalk.TreeWalk;
import org.eclipse.jgit.treewalk.filter.PathFilter;
import org.eclipse.jgit.util.io.DisabledOutputStream;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Callable;

/**
 * JGit 封装：仓库、提交、分支、回退、差异与远程同步。
 */
public final class GitService implements AutoCloseable {

    private static final int MAX_TEXT_BYTES = 2 * 1024 * 1024;
    private static final int COUNT_CAP = 5000;

    private final Repository repository;
    private final Git git;
    private final Account account;

    public static class TextDiff {
        public final DiffUtil.DiffResult result;
        public final boolean binary;
        public final String note;

        private TextDiff(DiffUtil.DiffResult result, boolean binary, String note) {
            this.result = result;
            this.binary = binary;
            this.note = note;
        }

        static TextDiff of(DiffUtil.DiffResult result) {
            return new TextDiff(result, false, null);
        }

        static TextDiff binary() {
            return new TextDiff(null, true, "二进制文件，无法以文本形式展示差异。");
        }

        static TextDiff tooLarge() {
            return new TextDiff(null, false, "文件超过 2MB，已跳过差异渲染。");
        }
    }

    public static class RepoSummary {
        public String branch = "";
        public String remoteUrl = "";
        public int commitCount;
        public boolean commitsTruncated;
        public int localBranches;
        public int remoteBranches;
        public int tags;
        public int changes;
    }

    private GitService(Repository repository, Account account) {
        this.repository = repository;
        this.account = account;
        this.git = new Git(repository);
        try {
            ensureIdentity();
        } catch (Exception e) {
            this.git.close();
            repository.close();
            throw GitException.of(e);
        }
    }

    public static boolean isRepository(File dir) {
        if (dir == null || !dir.isDirectory()) {
            return false;
        }
        FileRepositoryBuilder builder = new FileRepositoryBuilder();
        builder.findGitDir(dir);
        return builder.getGitDir() != null;
    }

    public static GitService open(File dir, Account account) {
        long start = System.currentTimeMillis();
        if (dir == null) {
            throw new GitException("请选择仓库目录。");
        }
        if (!dir.exists() || !dir.isDirectory()) {
            throw new GitException("目录不存在：" + dir.getAbsolutePath());
        }
        try {
            FileRepositoryBuilder builder = new FileRepositoryBuilder();
            builder.findGitDir(dir);
            if (builder.getGitDir() == null) {
                throw new GitException("该目录不是 Git 仓库（未找到 .git 文件夹）。请选择正确的仓库目录或使用“初始化仓库”。");
            }
            Repository repository = builder.build();
            GitService service = new GitService(repository, account);
            OperationLogger.record("打开仓库", dir.getAbsolutePath(), true,
                    System.currentTimeMillis() - start);
            return service;
        } catch (GitException e) {
            OperationLogger.record("打开仓库", dir.getAbsolutePath() + " → " + e.getMessage(), false,
                    System.currentTimeMillis() - start);
            throw e;
        } catch (Exception e) {
            OperationLogger.record("打开仓库", dir.getAbsolutePath() + " → " + e.getMessage(), false,
                    System.currentTimeMillis() - start);
            throw GitException.of(e);
        }
    }

    public static GitService init(File dir, Account account) {
        long start = System.currentTimeMillis();
        if (dir == null) {
            throw new GitException("请选择要初始化的目录。");
        }
        try {
            if (!dir.exists() && !dir.mkdirs()) {
                throw new GitException("无法创建目录：" + dir.getAbsolutePath());
            }
            try (Git created = Git.init().setDirectory(dir).call()) {
                // 初始化完成，随后重新以应用配置打开
            }
            OperationLogger.record("初始化仓库", dir.getAbsolutePath(), true,
                    System.currentTimeMillis() - start);
            return open(dir, account);
        } catch (GitException e) {
            throw e;
        } catch (Exception e) {
            OperationLogger.record("初始化仓库", dir.getAbsolutePath() + " → " + e.getMessage(), false,
                    System.currentTimeMillis() - start);
            throw GitException.of(e);
        }
    }

    public static GitService cloneRepository(String url, File dir, Account account, ProgressMonitor monitor) {
        long start = System.currentTimeMillis();
        try {
            if (url == null || url.trim().isEmpty()) {
                throw new GitException("请填写远程仓库地址。");
            }
            if (dir == null) {
                throw new GitException("请选择克隆到本地的目标文件夹。");
            }
            if (dir.exists() && dir.list() != null && dir.list().length > 0) {
                throw new GitException("目标文件夹不是空文件夹，请选择新的目录。");
            }
            if (!dir.exists() && !dir.mkdirs()) {
                throw new GitException("无法创建目标文件夹。");
            }
            if (account != null && account.isSsh()) {
                SshSupport.install(account);
            }
            CloneCommand command = Git.cloneRepository()
                    .setURI(url.trim())
                    .setDirectory(dir)
                    .setTimeout(180);
            if (monitor != null) {
                command.setProgressMonitor(monitor);
            }
            CredentialsProvider provider = credentials(account);
            if (provider != null) {
                command.setCredentialsProvider(provider);
            }
            try (Git cloned = command.call()) {
                // 克隆完成，随后重新以应用配置打开
            } catch (Exception cloneError) {
                if (!isSslProblem(cloneError)) {
                    throw cloneError;
                }
                // JGit 在部分 Windows 环境 TLS 握手失败：清理半成品后改用系统 Git + schannel
                deleteQuietly(dir);
                if (!dir.mkdirs()) {
                    throw new GitException("无法创建目标文件夹。", cloneError);
                }
                GitCli.Result cli = GitCli.runHttps(null, account, "clone", url.trim(),
                        dir.getAbsolutePath());
                if (!cli.ok()) {
                    throw new GitException("克隆失败：TLS 握手失败，系统 Git 回退也失败。\n" + cli.output,
                            cloneError);
                }
            }
            OperationLogger.record("克隆仓库", url + " → " + dir.getAbsolutePath(), true,
                    System.currentTimeMillis() - start);
            return open(dir, account);
        } catch (GitException e) {
            OperationLogger.record("克隆仓库", url + " → " + e.getMessage(), false,
                    System.currentTimeMillis() - start);
            throw e;
        } catch (Exception e) {
            OperationLogger.record("克隆仓库", url + " → " + e.getMessage(), false,
                    System.currentTimeMillis() - start);
            throw GitException.of(e);
        }
    }

    private void ensureIdentity() throws Exception {
        StoredConfig config = repository.getConfig();
        String name = config.getString("user", null, "name");
        String email = config.getString("user", null, "email");
        boolean changed = false;
        if (name == null || name.trim().isEmpty()) {
            name = account != null && !account.isGuest() && account.getUsername() != null
                    ? account.getUsername() : "GitUI User";
            config.setString("user", null, "name", name);
            changed = true;
        }
        if (email == null || email.trim().isEmpty()) {
            String prefix = name.replaceAll("[^A-Za-z0-9._-]", ".");
            if (prefix.isEmpty()) {
                prefix = "gitui";
            }
            config.setString("user", null, "email", prefix + "@gitui.local");
            changed = true;
        }
        if (changed) {
            config.save();
        }
    }

    private PersonIdent identity() {
        StoredConfig config = repository.getConfig();
        String name = config.getString("user", null, "name");
        String email = config.getString("user", null, "email");
        if (name == null || name.trim().isEmpty()) {
            name = "GitUI User";
        }
        if (email == null || email.trim().isEmpty()) {
            email = "gitui@local";
        }
        return new PersonIdent(name, email);
    }

    public File workTree() {
        return repository.getWorkTree();
    }

    public synchronized List<FileStatusInfo> status() {
        try {
            org.eclipse.jgit.api.Status status = git.status().call();
            List<FileStatusInfo> list = new ArrayList<>();
            for (String path : status.getConflicting()) {
                list.add(new FileStatusInfo(path, "U", FileStatusInfo.CONFLICT, false, true));
            }
            for (String path : status.getAdded()) {
                list.add(new FileStatusInfo(path, "A", FileStatusInfo.ADDED, true, false));
            }
            for (String path : status.getChanged()) {
                list.add(new FileStatusInfo(path, "M", FileStatusInfo.MODIFIED, true, false));
            }
            for (String path : status.getRemoved()) {
                list.add(new FileStatusInfo(path, "D", FileStatusInfo.DELETED, true, false));
            }
            for (String path : status.getModified()) {
                list.add(new FileStatusInfo(path, "M", FileStatusInfo.MODIFIED, false, false));
            }
            for (String path : status.getMissing()) {
                list.add(new FileStatusInfo(path, "D", FileStatusInfo.DELETED, false, false));
            }
            for (String path : status.getUntracked()) {
                list.add(new FileStatusInfo(path, "?", FileStatusInfo.UNTRACKED, false, false));
            }
            Collections.sort(list, (a, b) -> {
                int ra = rank(a);
                int rb = rank(b);
                if (ra != rb) {
                    return Integer.compare(ra, rb);
                }
                return a.getPath().compareToIgnoreCase(b.getPath());
            });
            return list;
        } catch (Exception e) {
            throw GitException.of(e);
        }
    }

    private int rank(FileStatusInfo info) {
        if (info.isConflict()) {
            return 0;
        }
        if ("?".equals(info.getCode())) {
            return 3;
        }
        return info.isStaged() ? 1 : 2;
    }

    public synchronized void stage(List<String> paths) {
        if (paths == null || paths.isEmpty()) {
            return;
        }
        final List<String> copy = new ArrayList<>(paths);
        logged("暂存文件", join(copy), () -> {
            List<String> existing = new ArrayList<>();
            List<String> missing = new ArrayList<>();
            for (String path : copy) {
                if (new File(repository.getWorkTree(), path.replace('/', File.separatorChar)).exists()) {
                    existing.add(path);
                } else {
                    missing.add(path);
                }
            }
            if (!existing.isEmpty()) {
                AddCommand command = git.add();
                for (String path : existing) {
                    command.addFilepattern(path);
                }
                command.call();
            }
            if (!missing.isEmpty()) {
                AddCommand command = git.add().setUpdate(true);
                for (String path : missing) {
                    command.addFilepattern(path);
                }
                command.call();
            }
            return null;
        });
    }

    public synchronized void stageAll() {
        logged("全部暂存", "全部工作区文件", () -> {
            git.add().addFilepattern(".").call();
            git.add().setUpdate(true).addFilepattern(".").call();
            return null;
        });
    }

    public synchronized void unstage(List<String> paths) {
        if (paths == null || paths.isEmpty()) {
            return;
        }
        final List<String> copy = new ArrayList<>(paths);
        logged("取消暂存", join(copy), () -> {
            try {
                ResetCommand command = git.reset();
                for (String path : copy) {
                    command.addPath(path);
                }
                command.call();
            } catch (RefNotFoundException | org.eclipse.jgit.api.errors.NoHeadException e) {
                org.eclipse.jgit.api.RmCommand command = git.rm().setCached(true);
                for (String path : copy) {
                    command.addFilepattern(path);
                }
                command.call();
            }
            return null;
        });
    }

    public synchronized void discardChanges(List<String> paths) {
        if (paths == null || paths.isEmpty()) {
            return;
        }
        final List<String> copy = new ArrayList<>(paths);
        logged("撤销修改", join(copy), () -> {
            for (String path : copy) {
                if (!existsInHead(path)) {
                    throw new GitException("文件 “" + path + "” 尚未被 Git 跟踪，无法撤销修改。");
                }
            }
            List<String> pathList = new ArrayList<>(copy);
            git.checkout().setStartPoint("HEAD").addPaths(pathList).call();
            return null;
        });
    }

    public synchronized String commit(String message, boolean amend) {
        final String text = message == null ? "" : message.trim();
        return logged("提交", firstLine(text), () -> {
            if (text.isEmpty()) {
                throw new GitException("提交信息不能为空。");
            }
            PersonIdent ident = identity();
            CommitCommand command = git.commit()
                    .setMessage(text)
                    .setAuthor(ident)
                    .setCommitter(ident);
            if (amend) {
                command.setAmend(true);
            }
            RevCommit commit = command.call();
            return commit.getName();
        });
    }

    public synchronized List<CommitInfo> log(int limit, String startRef) {
        try (RevWalk walk = new RevWalk(repository)) {
            walk.sort(RevSort.COMMIT_TIME_DESC);
            walk.sort(RevSort.TOPO_KEEP_BRANCH_TOGETHER, true);
            ObjectId start = startRef == null || startRef.trim().isEmpty()
                    ? repository.resolve(Constants.HEAD)
                    : repository.resolve(startRef);
            if (start == null) {
                return new ArrayList<>();
            }
            walk.markStart(walk.parseCommit(start));
            Map<String, List<String>> labels = collectRefLabels();
            List<CommitInfo> commits = new ArrayList<>();
            for (RevCommit commit : walk) {
                if (commits.size() >= limit) {
                    break;
                }
                commits.add(toInfo(commit, labels));
            }
            return commits;
        } catch (Exception e) {
            throw GitException.of(e);
        }
    }

    private Map<String, List<String>> collectRefLabels() throws Exception {
        Map<String, List<String>> labels = new HashMap<>();
        for (Ref ref : repository.getRefDatabase().getRefs()) {
            if (ref.getObjectId() == null) {
                continue;
            }
            String name = ref.getName();
            String label;
            if (name.startsWith("refs/heads/")) {
                label = name.substring("refs/heads/".length());
            } else if (name.startsWith("refs/remotes/")) {
                label = name.substring("refs/remotes/".length());
            } else if (name.startsWith("refs/tags/")) {
                label = "tag: " + name.substring("refs/tags/".length());
            } else {
                continue;
            }
            labels.computeIfAbsent(ref.getObjectId().getName(), key -> new ArrayList<>()).add(label);
        }
        Ref head = repository.exactRef(Constants.HEAD);
        if (head != null) {
            ObjectId id = head.getObjectId();
            if (id == null) {
                try {
                    id = repository.resolve(Constants.HEAD);
                } catch (Exception ignored) {
                }
            }
            if (id != null) {
                labels.computeIfAbsent(id.getName(), key -> new ArrayList<>()).add(0, "HEAD");
            }
        }
        for (List<String> values : labels.values()) {
            Collections.sort(values, (a, b) -> Integer.compare(refRank(a), refRank(b)));
        }
        return labels;
    }

    private int refRank(String label) {
        if ("HEAD".equals(label)) {
            return 0;
        }
        if (label.startsWith("tag: ")) {
            return 3;
        }
        return label.contains("/") ? 2 : 1;
    }

    private CommitInfo toInfo(RevCommit commit, Map<String, List<String>> labels) {
        CommitInfo info = new CommitInfo();
        info.setHash(commit.getName());
        info.setShortHash(commit.abbreviate(8).name());
        PersonIdent author = commit.getAuthorIdent();
        if (author != null) {
            info.setAuthor(author.getName());
            info.setEmail(author.getEmailAddress());
            info.setTime(author.getWhen());
        }
        info.setSubject(commit.getShortMessage());
        info.setMessage(commit.getFullMessage());
        for (RevCommit parent : commit.getParents()) {
            info.getParents().add(parent.getName());
        }
        List<String> refs = labels.get(commit.getName());
        if (refs != null) {
            info.setRefs(new ArrayList<>(refs));
        }
        return info;
    }

    public synchronized List<ChangedFile> filesOfCommit(String hash) {
        try (RevWalk walk = new RevWalk(repository);
             DiffFormatter formatter = new DiffFormatter(DisabledOutputStream.INSTANCE)) {
            RevCommit commit = walk.parseCommit(ObjectId.fromString(hash));
            formatter.setRepository(repository);
            formatter.setDiffComparator(RawTextComparator.DEFAULT);
            formatter.setDetectRenames(true);
            List<DiffEntry> entries;
            if (commit.getParentCount() == 0) {
                try (ObjectReader reader = repository.newObjectReader()) {
                    CanonicalTreeParser tree = new CanonicalTreeParser();
                    tree.reset(reader, commit.getTree());
                    entries = formatter.scan(new EmptyTreeIterator(), tree);
                }
            } else {
                RevCommit parent = walk.parseCommit(commit.getParent(0));
                entries = formatter.scan(parent.getTree(), commit.getTree());
            }
            List<ChangedFile> files = new ArrayList<>();
            int limit = 400;
            for (DiffEntry entry : entries) {
                if (files.size() >= limit) {
                    break;
                }
                int additions = 0;
                int deletions = 0;
                FileHeader header = formatter.toFileHeader(entry);
                if (header != null) {
                    for (Edit edit : header.toEditList()) {
                        additions += edit.getEndB() - edit.getBeginB();
                        deletions += edit.getEndA() - edit.getBeginA();
                    }
                }
                String type;
                switch (entry.getChangeType()) {
                    case ADD:
                        type = ChangedFile.ADD;
                        break;
                    case DELETE:
                        type = ChangedFile.DELETE;
                        break;
                    case RENAME:
                        type = ChangedFile.RENAME;
                        break;
                    case COPY:
                        type = ChangedFile.COPY;
                        break;
                    default:
                        type = ChangedFile.MODIFY;
                        break;
                }
                String path = entry.getChangeType() == DiffEntry.ChangeType.DELETE
                        ? entry.getOldPath() : entry.getNewPath();
                String oldPath = entry.getChangeType() == DiffEntry.ChangeType.RENAME
                        || entry.getChangeType() == DiffEntry.ChangeType.COPY ? entry.getOldPath() : null;
                files.add(new ChangedFile(path, oldPath, type, additions, deletions));
            }
            return files;
        } catch (Exception e) {
            throw GitException.of(e);
        }
    }

    public synchronized TextDiff diffOfCommitFile(String hash, String path) {
        try (RevWalk walk = new RevWalk(repository);
             DiffFormatter formatter = new DiffFormatter(DisabledOutputStream.INSTANCE)) {
            RevCommit commit = walk.parseCommit(ObjectId.fromString(hash));
            formatter.setRepository(repository);
            formatter.setDiffComparator(RawTextComparator.DEFAULT);
            formatter.setDetectRenames(true);
            List<DiffEntry> entries;
            if (commit.getParentCount() == 0) {
                try (ObjectReader reader = repository.newObjectReader()) {
                    CanonicalTreeParser tree = new CanonicalTreeParser();
                    tree.reset(reader, commit.getTree());
                    entries = formatter.scan(new EmptyTreeIterator(), tree);
                }
            } else {
                RevCommit parent = walk.parseCommit(commit.getParent(0));
                entries = formatter.scan(parent.getTree(), commit.getTree());
            }
            DiffEntry target = null;
            for (DiffEntry entry : entries) {
                if (path.equals(entry.getNewPath()) || path.equals(entry.getOldPath())) {
                    target = entry;
                    break;
                }
            }
            if (target == null) {
                throw new GitException("未在该提交中找到文件 “" + path + "” 的差异。");
            }
            byte[] oldBytes = readObject(target.getOldId(), target.getOldMode());
            byte[] newBytes = readObject(target.getNewId(), target.getNewMode());
            return buildDiff(oldBytes, newBytes);
        } catch (GitException e) {
            throw e;
        } catch (Exception e) {
            throw GitException.of(e);
        }
    }

    public synchronized TextDiff diffWorkingTree(String path, boolean staged) {
        try {
            byte[] oldBytes = readHeadBlob(path);
            byte[] newBytes;
            if (staged) {
                DirCache cache = repository.readDirCache();
                DirCacheEntry entry = cache.getEntry(path);
                newBytes = entry == null ? new byte[0]
                        : readObject(AbbreviatedObjectId.fromObjectId(entry.getObjectId()), FileMode.REGULAR_FILE);
            } else {
                File file = new File(repository.getWorkTree(), path.replace('/', File.separatorChar));
                if (!file.isFile()) {
                    newBytes = new byte[0];
                } else if (file.length() > MAX_TEXT_BYTES) {
                    newBytes = null;
                } else {
                    newBytes = Files.readAllBytes(file.toPath());
                }
            }
            return buildDiff(oldBytes, newBytes);
        } catch (Exception e) {
            throw GitException.of(e);
        }
    }

    private TextDiff buildDiff(byte[] oldBytes, byte[] newBytes) {
        if (oldBytes == null || newBytes == null) {
            return TextDiff.tooLarge();
        }
        if (DiffUtil.looksBinary(oldBytes) || DiffUtil.looksBinary(newBytes)) {
            return TextDiff.binary();
        }
        String oldText = new String(oldBytes, StandardCharsets.UTF_8);
        String newText = new String(newBytes, StandardCharsets.UTF_8);
        return TextDiff.of(DiffUtil.diff(oldText, newText));
    }

    private byte[] readObject(AbbreviatedObjectId id, FileMode mode) throws Exception {
        if (mode == null || FileMode.MISSING.equals(mode) || id == null) {
            return new byte[0];
        }
        ObjectId objectId = id.toObjectId();
        if (objectId == null || ObjectId.zeroId().equals(objectId)) {
            return new byte[0];
        }
        ObjectLoader loader = repository.open(objectId);
        if (loader.getSize() > MAX_TEXT_BYTES) {
            return null;
        }
        return loader.getBytes();
    }

    private byte[] readHeadBlob(String path) throws Exception {
        ObjectId head = repository.resolve(Constants.HEAD);
        if (head == null) {
            return new byte[0];
        }
        try (RevWalk walk = new RevWalk(repository)) {
            RevCommit commit = walk.parseCommit(head);
            try (TreeWalk treeWalk = new TreeWalk(repository)) {
                treeWalk.addTree(commit.getTree());
                treeWalk.setRecursive(true);
                treeWalk.setFilter(PathFilter.create(path));
                if (!treeWalk.next()) {
                    return new byte[0];
                }
                ObjectId blob = treeWalk.getObjectId(0);
                ObjectLoader loader = repository.open(blob);
                if (loader.getSize() > MAX_TEXT_BYTES) {
                    return null;
                }
                return loader.getBytes();
            }
        }
    }

    private boolean existsInHead(String path) throws Exception {
        ObjectId head = repository.resolve(Constants.HEAD);
        if (head == null) {
            return false;
        }
        try (RevWalk walk = new RevWalk(repository)) {
            RevCommit commit = walk.parseCommit(head);
            try (TreeWalk treeWalk = new TreeWalk(repository)) {
                treeWalk.addTree(commit.getTree());
                treeWalk.setRecursive(true);
                treeWalk.setFilter(PathFilter.create(path));
                return treeWalk.next();
            }
        }
    }

    public synchronized List<BranchInfo> branches() {
        try {
            String current = currentBranchName();
            List<BranchInfo> result = new ArrayList<>();
            try (RevWalk walk = new RevWalk(repository)) {
                for (Ref ref : git.branchList().call()) {
                    result.add(toBranch(ref, false, current, walk));
                }
                for (Ref ref : git.branchList().setListMode(ListBranchCommand.ListMode.REMOTE).call()) {
                    String name = Repository.shortenRefName(ref.getName());
                    if (name.endsWith("/HEAD")) {
                        continue;
                    }
                    result.add(toBranch(ref, true, current, walk));
                }
            }
            Collections.sort(result, (a, b) -> {
                if (a.isRemote() != b.isRemote()) {
                    return a.isRemote() ? 1 : -1;
                }
                return a.getName().compareToIgnoreCase(b.getName());
            });
            return result;
        } catch (Exception e) {
            throw GitException.of(e);
        }
    }

    private BranchInfo toBranch(Ref ref, boolean remote, String current, RevWalk walk) {
        String name = Repository.shortenRefName(ref.getName());
        String hash = "";
        String subject = "";
        if (ref.getObjectId() != null) {
            hash = ref.getObjectId().abbreviate(8).name();
            try {
                RevCommit commit = walk.parseCommit(ref.getObjectId());
                subject = commit.getShortMessage();
            } catch (Exception ignored) {
            }
        }
        boolean isCurrent = !remote && name.equals(current);
        return new BranchInfo(name, remote, isCurrent, hash, subject);
    }

    public synchronized void createBranch(String name, String startPoint) {
        final String branch = name == null ? "" : name.trim();
        logged("新建分支", branch, () -> {
            if (branch.isEmpty()) {
                throw new GitException("分支名不能为空。");
            }
            git.branchCreate()
                    .setName(branch)
                    .setStartPoint(startPoint == null || startPoint.trim().isEmpty() ? "HEAD" : startPoint)
                    .call();
            return null;
        });
    }

    public synchronized void checkoutBranch(String name) {
        logged("切换分支", name, () -> {
            git.checkout().setName(name).call();
            return null;
        });
    }

    public synchronized void deleteBranch(String name, boolean force) {
        logged("删除分支", name + (force ? "（强制）" : ""), () -> {
            if (name != null && name.equals(currentBranchName())) {
                throw new GitException("不能删除当前正在使用的分支。");
            }
            git.branchDelete().setBranchNames(name).setForce(force).call();
            return null;
        });
    }

    public synchronized MergeResult merge(String branchName) {
        long start = System.currentTimeMillis();
        try {
            Ref ref = repository.findRef("refs/heads/" + branchName);
            if (ref == null) {
                ref = repository.findRef("refs/remotes/" + branchName);
            }
            if (ref == null) {
                ref = repository.resolve(branchName) == null ? null : repository.findRef(branchName);
            }
            if (ref == null) {
                throw new GitException("找不到分支：" + branchName);
            }
            MergeResult result = git.merge()
                    .include(ref)
                    .setFastForward(MergeCommand.FastForwardMode.FF)
                    .call();
            boolean ok = result.getMergeStatus().isSuccessful();
            OperationLogger.record("合并分支", branchName + " → " + result.getMergeStatus(), ok,
                    System.currentTimeMillis() - start);
            if (!ok) {
                String message = mergeFailureMessage(result);
                throw new GitException(message);
            }
            return result;
        } catch (GitException e) {
            throw e;
        } catch (Exception e) {
            OperationLogger.record("合并分支", branchName + " → " + e.getMessage(), false,
                    System.currentTimeMillis() - start);
            throw GitException.of(e);
        }
    }

    public synchronized boolean mergeInProgress() {
        org.eclipse.jgit.lib.RepositoryState state = repository.getRepositoryState();
        return state == org.eclipse.jgit.lib.RepositoryState.MERGING
                || state == org.eclipse.jgit.lib.RepositoryState.MERGING_RESOLVED;
    }

    /** Abort the active merge using Git's own index and working tree recovery. */
    public synchronized void abortMerge() {
        logged("中止合并", workTree().getAbsolutePath(), () -> {
            if (!mergeInProgress()) {
                throw new GitException("当前没有进行中的合并。");
            }
            // JGit 5.x has no merge-abort command; use Git's documented recovery operation.
            GitCli.Result result = GitCli.run(repository.getWorkTree(), account, "merge", "--abort");
            if (!result.ok()) {
                throw new GitException("中止合并失败：" + result.output
                        + "\n请确认系统已安装 Git，再重试。");
            }
            return null;
        });
    }

    private String mergeFailureMessage(MergeResult result) {
        Map<String, int[][]> conflicts = result.getConflicts();
        if (conflicts != null && !conflicts.isEmpty()) {
            return "合并产生冲突：" + join(new ArrayList<>(conflicts.keySet()))
                    + "。请到“工作区”解决冲突文件，然后提交。";
        }
        Map<String, ?> failing = result.getFailingPaths();
        if (failing != null && !failing.isEmpty()) {
            return "合并失败：" + join(new ArrayList<>(failing.keySet()));
        }
        return "合并未成功，状态：" + result.getMergeStatus();
    }

    public synchronized void reset(String hash, String mode) {
        final String type = mode == null ? "mixed" : mode.toLowerCase();
        logged("版本回退(" + type + ")", shortHash(hash), () -> {
            ObjectId target = repository.resolve(hash);
            if (target == null) {
                throw new GitException("找不到目标提交：" + hash);
            }
            ResetCommand.ResetType resetType;
            if ("soft".equals(type)) {
                resetType = ResetCommand.ResetType.SOFT;
            } else if ("hard".equals(type)) {
                resetType = ResetCommand.ResetType.HARD;
            } else {
                resetType = ResetCommand.ResetType.MIXED;
            }
            git.reset().setMode(resetType).setRef(target.getName()).call();
            return null;
        });
    }

    public synchronized String revert(String hash) {
        final String target = hash;
        return logged("撤销提交(revert)", shortHash(hash), () -> {
            try (RevWalk walk = new RevWalk(repository)) {
                RevCommit commit = walk.parseCommit(ObjectId.fromString(target));
                RevCommit result = git.revert().include(commit).call();
                if (result == null) {
                    throw new GitException("撤销提交产生冲突，请在工作区解决冲突后提交。");
                }
                return result.getName();
            }
        });
    }

    public synchronized List<String> tags() {
        try {
            List<String> tags = new ArrayList<>();
            for (Ref ref : git.tagList().call()) {
                tags.add(Repository.shortenRefName(ref.getName()));
            }
            Collections.sort(tags);
            return tags;
        } catch (Exception e) {
            throw GitException.of(e);
        }
    }

    public synchronized void createTag(String name) {
        final String tag = name == null ? "" : name.trim();
        logged("创建标签", tag, () -> {
            if (tag.isEmpty()) {
                throw new GitException("标签名不能为空。");
            }
            git.tag().setName(tag).call();
            return null;
        });
    }

    public synchronized void deleteTag(String name) {
        logged("删除标签", name, () -> {
            git.tagDelete().setTags(name).call();
            return null;
        });
    }

    public synchronized String remoteUrl() {
        StoredConfig config = repository.getConfig();
        String url = config.getString("remote", "origin", "url");
        if (url == null || url.trim().isEmpty()) {
            for (String remote : config.getSubsections("remote")) {
                url = config.getString("remote", remote, "url");
                if (url != null && !url.trim().isEmpty()) {
                    return url;
                }
            }
            return "";
        }
        return url;
    }

    public synchronized void setRemoteUrl(String url) {
        final String value = url == null ? "" : url.trim();
        logged("配置远程仓库", value, () -> {
            if (value.isEmpty()) {
                throw new GitException("远程仓库地址不能为空。");
            }
            StoredConfig config = repository.getConfig();
            config.setString("remote", "origin", "url", value);
            if (config.getString("remote", "origin", "fetch") == null) {
                config.setString("remote", "origin", "fetch", "+refs/heads/*:refs/remotes/origin/*");
            }
            config.save();
            return null;
        });
    }

    public synchronized void fetch(ProgressMonitor monitor) {
        String branch = currentBranchName();
        long start = System.currentTimeMillis();
        try {
            if (remoteUrl().isEmpty()) {
                throw new GitException("尚未配置远程仓库 origin。");
            }
            FetchCommand command = git.fetch().setRemote("origin").setTimeout(180);
            if (monitor != null) {
                command.setProgressMonitor(monitor);
            }
            applyAuth(command);
            org.eclipse.jgit.transport.FetchResult result = command.call();
            OperationLogger.record("获取更新", "origin · " + result.getTrackingRefUpdates().size()
                    + " 个远程分支", true, System.currentTimeMillis() - start);
        } catch (Exception e) {
            GitCli.Result fallback = runFallback("fetch", "origin");
            if (fallback != null && fallback.ok()) {
                OperationLogger.record("获取更新（系统 Git）", "origin", true,
                        System.currentTimeMillis() - start);
                return;
            }
            OperationLogger.record("获取更新", e.getMessage(), false, System.currentTimeMillis() - start);
            throw withFallback(GitException.of(e), fallback);
        }
    }

    public synchronized MergeResult pull(ProgressMonitor monitor) {
        String branch = currentBranchName();
        if (branch == null) {
            throw new GitException("当前处于游离 HEAD 状态，无法拉取。请先切换到分支。");
        }
        long start = System.currentTimeMillis();
        try {
            if (remoteUrl().isEmpty()) {
                throw new GitException("尚未配置远程仓库 origin。");
            }
            PullCommand command = git.pull()
                    .setRemote("origin")
                    .setRemoteBranchName(branch)
                    .setTimeout(180);
            if (monitor != null) {
                command.setProgressMonitor(monitor);
            }
            applyAuth(command);
            PullResult result = command.call();
            MergeResult merge = result.getMergeResult();
            if (merge != null && !merge.getMergeStatus().isSuccessful()) {
                OperationLogger.record("拉取", "origin/" + branch + " → " + merge.getMergeStatus(),
                        false, System.currentTimeMillis() - start);
                throw new GitException(mergeFailureMessage(merge));
            }
            OperationLogger.record("拉取", "origin/" + branch + " → " + branch, true,
                    System.currentTimeMillis() - start);
            return merge;
        } catch (GitException e) {
            throw e;
        } catch (Exception e) {
            GitCli.Result fallback = runFallback("pull", "origin", branch);
            if (fallback != null && fallback.ok()) {
                OperationLogger.record("拉取（系统 Git）", "origin/" + branch, true,
                        System.currentTimeMillis() - start);
                return null;
            }
            OperationLogger.record("拉取", e.getMessage(), false, System.currentTimeMillis() - start);
            throw withFallback(GitException.of(e), fallback);
        }
    }

    public synchronized String push(boolean force, ProgressMonitor monitor) {
        String branch = currentBranchName();
        if (branch == null) {
            throw new GitException("当前处于游离 HEAD 状态，无法推送。请先切换到分支。");
        }
        long start = System.currentTimeMillis();
        boolean fallbackSucceeded = false;
        GitCli.Result fallback = null;
        try {
            if (remoteUrl().isEmpty()) {
                throw new GitException("尚未配置远程仓库 origin，请在“远程同步”页面填写仓库地址。");
            }
            PushCommand command = git.push()
                    .setRemote("origin")
                    .setRefSpecs(new RefSpec("refs/heads/" + branch + ":refs/heads/" + branch))
                    .setForce(force)
                    .setTimeout(180);
            if (monitor != null) {
                command.setProgressMonitor(monitor);
            }
            applyAuth(command);
            Iterable<PushResult> results = callPush(command);
            boolean ok = false;
            boolean upToDate = false;
            StringBuilder detail = new StringBuilder();
            for (PushResult result : results) {
                for (RemoteRefUpdate update : result.getRemoteUpdates()) {
                    detail.append(update.getRemoteName()).append(": ").append(update.getStatus());
                    if (update.getMessage() != null && !update.getMessage().isEmpty()) {
                        detail.append(" (").append(update.getMessage()).append(")");
                    }
                    detail.append("; ");
                    if (update.getStatus() == RemoteRefUpdate.Status.OK) {
                        ok = true;
                    }
                    if (update.getStatus() == RemoteRefUpdate.Status.UP_TO_DATE) {
                        upToDate = true;
                    }
                }
            }
            if (!ok && !upToDate) {
                throw new GitException(pushFailureMessage(detail.toString()));
            }
            syncRemoteTracking(branch);
            String summary = upToDate && !ok
                    ? "已经是最新版本，无需推送。"
                    : "推送成功：" + branch + " → origin/" + branch;
            OperationLogger.record("推送", summary + " " + detail, true,
                    System.currentTimeMillis() - start);
            return summary;
        } catch (GitException e) {
            fallback = force
                    ? runFallback("push", "--force", "origin", branch)
                    : runFallback("push", "origin", branch);
            if (fallback != null && fallback.ok()) {
                fallbackSucceeded = true;
                syncRemoteTracking(branch);
                OperationLogger.record("推送（系统 Git）", branch + " → origin/" + branch, true,
                        System.currentTimeMillis() - start);
                return "推送成功：" + branch + " → origin/" + branch + "（系统 Git）";
            }
            OperationLogger.record("推送", e.getMessage(), false, System.currentTimeMillis() - start);
            throw withFallback(withRemoteHint(e), fallback);
        } catch (Exception e) {
            if (isSslProblem(e)) {
                GitCli.Result https = force
                        ? GitCli.runHttps(workTree(), account, "push", "--force", "origin", branch)
                        : GitCli.runHttps(workTree(), account, "push", "origin", branch);
                if (https.ok()) {
                    syncRemoteTracking(branch);
                    OperationLogger.record("推送（系统 Git · schannel）",
                            branch + " → origin/" + branch, true, System.currentTimeMillis() - start);
                    return "推送成功：" + branch + " → origin/" + branch + "（系统 Git · schannel）";
                }
            }
            fallback = force
                    ? runFallback("push", "--force", "origin", branch)
                    : runFallback("push", "origin", branch);
            if (fallback != null && fallback.ok()) {
                fallbackSucceeded = true;
                syncRemoteTracking(branch);
                OperationLogger.record("推送（系统 Git）", branch + " → origin/" + branch, true,
                        System.currentTimeMillis() - start);
                return "推送成功：" + branch + " → origin/" + branch + "（系统 Git）";
            }
            OperationLogger.record("推送", e.getMessage(), false, System.currentTimeMillis() - start);
            throw withFallback(withRemoteHint(GitException.of(e)), fallback);
        }
    }

    /** 远程地址与登录平台不一致时，给出比"认证失败"更具体的原因。 */
    private GitException withRemoteHint(GitException original) {
        String hint = RemoteGuard.mismatch(remoteUrl(), account);
        return hint == null ? original
                : new GitException(original.getMessage() + "\n\n" + hint, original);
    }

    /** JDK8 + JGit 偶发 TLS 握手失败，自动重连一次再判定。 */
    private Iterable<PushResult> callPush(PushCommand command) throws Exception {
        try {
            return command.call();
        } catch (Exception first) {
            if (!isSslProblem(first)) {
                throw first;
            }
            try {
                Thread.sleep(800);
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }
            try {
                return command.call();
            } catch (Exception second) {
                if (isSslProblem(second)) {
                    throw new GitException("与远程仓库的 TLS 连接失败（SSL problems）。已自动重试一次仍失败，通常是网络波动或代理拦截；可以稍后再点一次推送，或改用 SSH 方式。",
                            second);
                }
                throw second;
            }
        }
    }

    private static void deleteQuietly(File dir) {
        File[] children = dir.listFiles();
        if (children == null) {
            return;
        }
        for (File child : children) {
            deleteRecursively(child);
        }
    }

    private static void deleteRecursively(File file) {
        File[] children = file.listFiles();
        if (children != null) {
            for (File child : children) {
                deleteRecursively(child);
            }
        }
        //noinspection ResultOfMethodCallIgnored
        file.delete();
    }

    private static boolean isSslProblem(Throwable error) {
        Throwable current = error;
        while (current != null) {
            String message = current.getMessage();
            if (message != null && (message.contains("SSL") || message.contains("Secure connection"))) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }

    private String pushFailureMessage(String detail) {
        return "推送失败：远端拒绝了本次更新。若远端包含本地没有的提交，请先拉取；"
                + "如确认覆盖请勾选“强制推送”。\n" + detail;
    }

    private void syncRemoteTracking(String branch) {
        try {
            Ref local = repository.exactRef("refs/heads/" + branch);
            if (local == null || local.getObjectId() == null) {
                return;
            }
            RefUpdate update = repository.updateRef("refs/remotes/origin/" + branch);
            update.setNewObjectId(local.getObjectId());
            update.setForceUpdate(true);
            update.setRefLogMessage("gitui: sync after push", false);
            update.update();
        } catch (Exception ignored) {
        }
    }

    private GitCli.Result runFallback(String... args) {
        if (!GitCli.supportsFallback(account)) {
            return null;
        }
        return GitCli.run(repository.getWorkTree(), account, args);
    }

    private GitException withFallback(GitException original, GitCli.Result fallback) {
        if (fallback == null) {
            return original;
        }
        return new GitException(original.getMessage() + "\n\n系统 Git 回退输出：\n" + fallback.output,
                original);
    }

    public synchronized int[] aheadBehind() {
        String branch = currentBranchName();
        if (branch == null) {
            return new int[]{-1, -1};
        }
        try {
            Ref local = repository.exactRef("refs/heads/" + branch);
            Ref remote = repository.exactRef("refs/remotes/origin/" + branch);
            if (local == null || remote == null || local.getObjectId() == null || remote.getObjectId() == null) {
                return new int[]{-1, -1};
            }
            return new int[]{countExclusive(local, remote), countExclusive(remote, local)};
        } catch (Exception e) {
            return new int[]{-1, -1};
        }
    }

    private int countExclusive(Ref include, Ref exclude) throws Exception {
        try (RevWalk walk = new RevWalk(repository)) {
            walk.markStart(walk.parseCommit(include.getObjectId()));
            walk.markUninteresting(walk.parseCommit(exclude.getObjectId()));
            int count = 0;
            for (RevCommit ignored : walk) {
                if (++count >= COUNT_CAP) {
                    break;
                }
            }
            return count;
        }
    }

    public synchronized String currentBranchName() {
        try {
            Ref head = repository.exactRef(Constants.HEAD);
            if (head == null) {
                return null;
            }
            if (head.isSymbolic()) {
                String target = head.getTarget().getName();
                if (target.startsWith("refs/heads/")) {
                    return target.substring("refs/heads/".length());
                }
                return Repository.shortenRefName(target);
            }
            return null;
        } catch (Exception e) {
            return null;
        }
    }

    public synchronized String currentBranchDisplay() {
        try {
            Ref head = repository.exactRef(Constants.HEAD);
            if (head == null) {
                return "未初始化";
            }
            if (head.isSymbolic()) {
                return Repository.shortenRefName(head.getTarget().getName());
            }
            ObjectId id = head.getObjectId();
            return id == null ? "空仓库" : id.abbreviate(8).name() + " · 游离 HEAD";
        } catch (Exception e) {
            return "未知";
        }
    }

    public synchronized int commitCount() {
        try (RevWalk walk = new RevWalk(repository)) {
            ObjectId head = repository.resolve(Constants.HEAD);
            if (head == null) {
                return 0;
            }
            walk.markStart(walk.parseCommit(head));
            int count = 0;
            for (RevCommit ignored : walk) {
                if (++count >= COUNT_CAP) {
                    break;
                }
            }
            return count;
        } catch (Exception e) {
            return 0;
        }
    }

    public synchronized RepoSummary summary() {
        RepoSummary summary = new RepoSummary();
        summary.branch = currentBranchDisplay();
        summary.remoteUrl = remoteUrl();
        summary.commitCount = commitCount();
        summary.commitsTruncated = summary.commitCount >= COUNT_CAP;
        List<BranchInfo> all = branches();
        for (BranchInfo branch : all) {
            if (branch.isRemote()) {
                summary.remoteBranches++;
            } else {
                summary.localBranches++;
            }
        }
        summary.tags = tags().size();
        summary.changes = status().size();
        return summary;
    }

    private void applyAuth(TransportCommand<?, ?> command) {
        if (account == null || account.isGuest()) {
            return;
        }
        if (account.isSsh()) {
            SshSupport.install(account);
            return;
        }
        CredentialsProvider provider = credentials(account);
        if (provider != null) {
            command.setCredentialsProvider(provider);
        }
    }

    private static CredentialsProvider credentials(Account account) {
        if (account == null || account.isGuest()) {
            return null;
        }
        String user = account.getUsername();
        String secret = account.getPlainSecret();
        if (secret == null || secret.isEmpty()) {
            secret = CryptoUtil.decrypt(account.getSecretEnc());
        }
        if (user == null || user.trim().isEmpty()) {
            user = "git";
        }
        if (secret == null || secret.isEmpty()) {
            return null;
        }
        return new UsernamePasswordCredentialsProvider(user, secret);
    }

    private String shortHash(String hash) {
        if (hash == null) {
            return "";
        }
        return hash.length() > 8 ? hash.substring(0, 8) : hash;
    }

    private String firstLine(String text) {
        if (text == null) {
            return "";
        }
        int index = text.indexOf('\n');
        String line = index >= 0 ? text.substring(0, index) : text;
        return line.length() > 60 ? line.substring(0, 60) + "…" : line;
    }

    private String join(List<String> values) {
        if (values == null || values.isEmpty()) {
            return "";
        }
        LinkedHashSet<String> set = new LinkedHashSet<>(values);
        StringBuilder builder = new StringBuilder();
        int count = 0;
        for (String value : set) {
            if (count > 0) {
                builder.append(", ");
            }
            builder.append(value);
            if (++count >= 4) {
                if (set.size() > count) {
                    builder.append(" 等 ").append(set.size()).append(" 个文件");
                }
                break;
            }
        }
        return builder.toString();
    }

    private <T> T logged(String action, String detail, Callable<T> task) {
        long start = System.currentTimeMillis();
        try {
            T result = task.call();
            OperationLogger.record(action, detail, true, System.currentTimeMillis() - start);
            return result;
        } catch (GitException e) {
            OperationLogger.record(action, detail + " → " + e.getMessage(), false,
                    System.currentTimeMillis() - start);
            throw e;
        } catch (Exception e) {
            OperationLogger.record(action, detail + " → " + e.getMessage(), false,
                    System.currentTimeMillis() - start);
            throw GitException.of(e);
        }
    }

    @Override
    public synchronized void close() {
        try {
            git.close();
        } catch (Exception ignored) {
        }
        try {
            repository.close();
        } catch (Exception ignored) {
        }
    }
}
