package gitlet;

import java.io.File;
import java.io.IOException;
import java.util.*;


// TODO: any imports you need here

/**
 * Represents a gitlet repository.
 *  TODO: It's a good idea to give a description here of what else this Class
 *  does at a high level.
 *
 * @author TODO
 */
public class Repository {
    /**
     * TODO: add instance variables here.
     *
     * List all instance variables of the Repository class here with a useful
     * comment above them describing what that variable represents and how that
     * variable is used. We've provided two examples for you.
     */


    /**
     * The current working directory.
     */
    public static final File CWD = new File(System.getProperty("user.dir"));
    /**
     * The .gitlet directory.
     */
    public static final File GITLET_DIR = Utils.join(CWD, ".gitlet");

    /**
     * DIR
     */
    public static final File OBJECTS_DIR = Utils.join(GITLET_DIR, "objects");
    public static final File COMMIT_DIR = Utils.join(OBJECTS_DIR, "commits");
    public static final File BLOB_DIR = Utils.join(OBJECTS_DIR, "blobs");

    public static final File REFS_DIR = Utils.join(GITLET_DIR, "refs");
    public static final File HEADS_DIR = Utils.join(REFS_DIR, "heads");

    /**
     * FILE
     */
    public static final File INDEX_FILE = new File(GITLET_DIR, "index");
    public static final File HEAD_FILE = new File(GITLET_DIR, "HEAD");
    static final File MASTER_FILE = Utils.join(HEADS_DIR, "master");


    /* TODO: fill in the rest of this class. */
    public static void init() {
        // 检查是否已存在Gitlet系统
        if (GITLET_DIR.exists()) {
            System.out.println("A Gitlet version-control system already exists in the current directory.");
            System.exit(0);
        }


        try {
            // 创建主目录结构
            GITLET_DIR.mkdir();
            OBJECTS_DIR.mkdir();
            REFS_DIR.mkdir();
            HEADS_DIR.mkdir();
            COMMIT_DIR.mkdir();
            BLOB_DIR.mkdir();

            INDEX_FILE.createNewFile();
            HEAD_FILE.createNewFile();
        } catch (IOException e) {
            e.printStackTrace();
        }


        // 创建初始commit
        Commit initialCommit = new Commit();
        initialCommit.save(); // 保存commit到objects

        // 创建并设置HEAD指向master
        Utils.writeContents(HEAD_FILE, "ref: refs/heads/master");

        // 创建master分支指针指向初始提交
        Utils.writeContents(MASTER_FILE, initialCommit.getId());

        Index index = new Index();
        index.save();
    }

    public static void add(String file_path) {
        // 处理暂存文件被删除的情况
        Index index = Utils.readObject(Repository.INDEX_FILE, Index.class);
        File file = new File(file_path);
        if (!file.exists()) {
            if (index.getAdditionArea().containsKey(file_path)) {
                index.getAdditionArea().remove(file_path);
                index.getRemovalArea().add(file_path);
            } else {
                System.out.println("File does not exist.");
                System.exit(0);
            }
        }
        Blob b = new Blob(file.getName(), Utils.readContents(file), file_path);

        // 获取当前分支最新提交
        Commit currentCommit = getBranchCurrentCommit();

        if (currentCommit.has_same_blob(b)) {
            // 文件内容与当前提交相同，取消任何暂存标记
            index.getAdditionArea().remove(b.id);
            index.getRemovalArea().remove(b.id);
            System.out.println("File content identical to current commit. Unstaging if previously staged.");
        } else {
            // 文件内容不同或文件是新的，添加到新增暂存区
            index.getAdditionArea().put(file_path, b.id);
            index.getRemovalArea().remove(file_path); // 如果之前在删除区，移除

            // 将Blob保存到对象数据库（如果不存在）
            b.save();
        }
        index.save();
    }


    public static void Commit(String message) {
        // 1. 检查暂存区是否为空，为空无法提交
        Index index = Utils.readObject(Repository.INDEX_FILE, Index.class);
        if (index.getAdditionArea().size() == 0 && index.getRemovalArea().size() == 0) {
            System.out.println("nothing to commit");
            System.exit(0);
        }

        // 2. 获取当前分支的最新提交
        Commit parent = getBranchCurrentCommit();

        // check Changes not staged for commit
        // 获取被修改和被删除的暂存区文件
        Set<String> deleteStagedFiles = getDeleteStagedFiles();
        Set<String> modifiedStagedFiles = getModifiedStagedFiles();
        if (!deleteStagedFiles.isEmpty() || !modifiedStagedFiles.isEmpty()) {
            System.out.println("Changes not staged for commit");
            System.exit(0);
        }
        // 3. 修改提交中文件 -> blob的映射 （file2blob
        Map<String, String> file2blob = new HashMap<>(parent.getFile2blob());
        Map<String, String> changedFile2blob = index.getAdditionArea();
        Set<String> deleteFile = index.getRemovalArea();

        // 3.1 删除commit中本次需要移除的文件
        for (String file : deleteFile) {
            file2blob.remove(file);
        }
        // 3.2 修改文件的对应关系
        for (Map.Entry<String, String> entry : changedFile2blob.entrySet()) {
            String fileName = entry.getKey();
            String blob = entry.getValue();
            file2blob.put(fileName, blob);
        }

        // 4. 保存提交，指向父提交，保存
        Commit newCommit = new Commit(message, parent.getId(), file2blob);
        setBranchCurrentCommit(newCommit);
        newCommit.save();

        // 5. 清空暂存区
        index = new Index();

        // todo 6. 将分支的头指针指向最新提交
        index.save();
    }

    public static void Remove(String file_path) {
        Index index = Utils.readObject(Repository.INDEX_FILE, Index.class);
        Map<String, String> additionArea = index.getAdditionArea();
        Commit commit = getBranchCurrentCommit();
        Map<String, String> file2blob = commit.getFile2blob();
        if (!additionArea.containsKey(file_path) && !file2blob.containsKey(file_path)) {
            System.out.println("No reason to remove the file.");
            System.exit(0);
        }
        if (additionArea.containsKey(file_path)) {
            index.getAdditionArea().remove(file_path);
            return;
        }
        // 添加到删除暂存区
        index.getRemovalArea().add(file_path);
        // 从工作目录中删除文件
        deleteFileUsingFileClass(file_path);

        // 持久化暂存区
        index.save();
    }



    /**
     * 设置当前分支的最新提交
     */
    private static void setBranchCurrentCommit(Commit commit) {
        // 读取HEAD文件找到当前分支
        String headContent = Utils.readContentsAsString(HEAD_FILE);
        String branchName = headContent.replace("ref: refs/heads/", "");

        // 读取分支指针文件获取最新提交的SHA1
        File branchFile = new File(HEADS_DIR, branchName);

        // 创建master分支指针指向初始提交
        Utils.writeContents(branchFile, commit.getId());
    }

    /**
     * print message of current branch
     */
    public static void log() {
        Commit commit = getBranchCurrentCommit();
        while (commit != null) {
            System.out.print(commit);
            commit = getCommitById(commit.getParent());
        }
    }

    /**
     * print message of current branch
     */
    public static void GlobalLog() {
        List<String> commitIds = Utils.plainFilenamesIn(Repository.COMMIT_DIR);
        for (String commitId : commitIds) {
            Commit commit = getCommitById(commitId);
            if (commit != null) {
                System.out.println(commit);
            }
        }
    }

    /**
     * print message of current branch
     */
    public static void Find(String word) {
        List<String> commitIds = Utils.plainFilenamesIn(Repository.COMMIT_DIR);
        List<String> result = new ArrayList<>();
        for (String commitId : commitIds) {
            File commitFile = new File(COMMIT_DIR, commitId);
            String content = Utils.readContentsAsString(commitFile);
            if (content.contains(word)) {
                result.add(commitId);
            }
        }
        if (result.isEmpty()) {
            System.out.println("Found no commit with that message.");
            System.exit(0);
        }
        for (String commitId : result) {
            System.out.println(commitId);
        }
    }

    /**
     * print message of current branch
     */
    public static void Status() {
        // 1. print branches
        String headContent = Utils.readContentsAsString(HEAD_FILE);
        String curBranchName = headContent.replace("ref: refs/heads/", "");
        System.out.println("=== Branches ===");
        System.out.println(curBranchName + " <-*");
        List<String> branchNames = Utils.plainFilenamesIn(Repository.REFS_DIR);
        branchNames.remove(curBranchName);
        for (String branchName : branchNames) {
            System.out.println(branchName);
        }

        Index index = Utils.readObject(Repository.INDEX_FILE, Index.class);
        Map<String, String> additionArea = index.getAdditionArea();
        Set<String> removalArea = index.getRemovalArea();
        List<String> wokingAreaFiles = Utils.plainFilenamesIn(CWD);

        Commit branchCurrentCommit = getBranchCurrentCommit();
        Map<String, String> commitFile2blob = branchCurrentCommit.getFile2blob();

        List<String> stagedFiles = new ArrayList<>();
        List<String> untrackedFile = new ArrayList<>();
        Set<String> deletedFiles = getDeleteStagedFiles();
        Set<String> modifiedStagedFile = getModifiedStagedFiles();
        for (String workingAreaFile : wokingAreaFiles) {
            if (!additionArea.containsKey(workingAreaFile) && !commitFile2blob.containsKey(workingAreaFile)) {
                untrackedFile.add(workingAreaFile);
            }
        }

        for (String stagedFile : additionArea.keySet()) {
            if (!modifiedStagedFile.contains(stagedFile) &&
                    !deletedFiles.contains(stagedFile)) {
                stagedFiles.add(stagedFile);
            }
        }


        // 2. print staged files
        System.out.println();
        System.out.println("=== Staged Files ===");
        for (String stagedFile : additionArea.keySet()) {
            System.out.println(stagedFile);
        }

        // 3. print removed files
        System.out.println();
        System.out.println("=== Removed Files ===");
        for (String stagedFile : removalArea) {
            System.out.println(stagedFile);
        }

        // 4. print modified files
        System.out.println();
        System.out.println("=== Modification Not Staged  For Commit ===");
        for (String modifiedFile : modifiedStagedFile) {
            System.out.println(modifiedFile + " (modified)");
        }
        for (String deleteFile : deletedFiles) {
            System.out.println(deleteFile + " (deleted)");
        }

        // 5. print untracked files
        System.out.println();
        System.out.println("=== Untracked Files ===");
        for (String stagedFile : untrackedFile) {
            System.out.println(stagedFile);
        }
    }

    public static void CheckoutFile(String fileName,String commitId) {
        // 1. check if the file exist
        File file = new File(fileName);
        if (!file.exists()) {
            System.out.println("File does not exist in that commit.");
            System.exit(0);
        }

        // 2. get commit
        Commit commit;
        if(commitId == null) {
            commit = getBranchCurrentCommit();
        }else{
            commit = getCommitById(commitId);
        }
        Map<String, String> file2blob = commit.getFile2blob();

        // 3. get file's blob
        String commitBlobId = file2blob.get(fileName);
        Blob blob = getBlobById(commitBlobId);

        // 4. overwrite the file
        Utils.writeContents(file, blob.getContent());
    }

    /**
     * 获取被修改但是还没有暂存的文件
     */
    static Set<String> getModifiedStagedFiles() {
        Set<String> modifiedStagedFiles = new HashSet<>();

        // 1. 获取暂存区的文件
        Index index = Utils.readObject(Repository.INDEX_FILE, Index.class);
        Map<String, String> additionArea = index.getAdditionArea();
        // 2. 获取工作区的文件, 计算其blob的 sha1值对比暂存区是否有变化
        List<String> wokingAreaFiles = Utils.plainFilenamesIn(CWD);
        Map<String, String> wokingAreaFilesToBlobId = new HashMap<>();
        for (String wokingAreaFile : wokingAreaFiles) {
            File wokingFile = new File(wokingAreaFile);
            byte[] content = Utils.readContents(wokingFile);
            String blobId = Blob.generateBlobId(wokingAreaFile, content);
            wokingAreaFilesToBlobId.put(wokingAreaFile, blobId);
        }
        for (String stagedFile : additionArea.keySet()) {
            if (wokingAreaFilesToBlobId.containsKey(stagedFile)
                    && !additionArea.get(stagedFile).equals(wokingAreaFilesToBlobId.get(stagedFile))) {
                modifiedStagedFiles.add(stagedFile);
            }
        }

        // 3. 获取前一次提交的文件
        Commit commit = getBranchCurrentCommit();
        Map<String, String> file2blob = commit.getFile2blob();
        for (String commitFile : file2blob.keySet()) {
            if (!additionArea.containsKey(commitFile)
                    && !file2blob.get(commitFile).equals(wokingAreaFilesToBlobId.get(commitFile))) {
                modifiedStagedFiles.add(commitFile);
            }
        }


        return modifiedStagedFiles;
    }

    /**
     * 获取被修改但是还没有暂存的文件
     */
    static Set<String> getDeleteStagedFiles() {
        Set<String> deletedFiles = new HashSet<>();

        // 1. 获取暂存区的文件
        Index index = Utils.readObject(Repository.INDEX_FILE, Index.class);
        Map<String, String> additionArea = index.getAdditionArea();

        // 2. 获取工作区的文件
        List<String> wokingAreaFiles = Utils.plainFilenamesIn(CWD);

        // 3. 找到原本被暂存，但是在工作区中被删除的文件
        for (String stagedFile : additionArea.keySet()) {
            if (!wokingAreaFiles.contains(stagedFile)) {
                deletedFiles.add(stagedFile);
                additionArea.remove(stagedFile);
            }
        }

        // 4. 获取前一次提交的文件
        Commit commit = getBranchCurrentCommit();
        Map<String, String> file2blob = commit.getFile2blob();
        for (String commitFile : file2blob.keySet()) {
            if (!wokingAreaFiles.contains(commitFile)) {
                deletedFiles.add(commitFile);
            }
        }

        return deletedFiles;
    }

    /**
     * 使用File类删除文件
     */
    public static boolean deleteFileUsingFileClass(String filePath) {
        File file = new File(filePath);
        if (file.exists()) {
            return file.delete();
        }
        return false;
    }

    /**
     * 获取当前分支的最新提交
     */
    private static Commit getBranchCurrentCommit() {
        // 读取HEAD文件找到当前分支
        String headContent = Utils.readContentsAsString(HEAD_FILE);
        String branchName = headContent.replace("ref: refs/heads/", "");

        // 读取分支指针文件获取最新提交的SHA1
        File branchFile = new File(HEADS_DIR, branchName);
        String commitSha1 = Utils.readContentsAsString(branchFile);

        return getCommitById(commitSha1);
    }

    public static Commit getCommitById(String id) {
        if (id == null) {
            return null;
        }
        File commitFile = new File(COMMIT_DIR, id);

        // 从对象数据库读取提交
        return Utils.readObject(commitFile, Commit.class);
    }

    private static Blob getBlobById(String id) {
        if (id == null) {
            return null;
        }
        File blobFile = new File(BLOB_DIR, id);

        // 从对象数据库读取提交
        return Utils.readObject(blobFile, Blob.class);
    }
}
