package gitlet;

import java.io.File;
import java.io.Serializable;

public class Blob implements Serializable {

    static final File BLOB_FOLDER = Repository.BLOB_DIR;
    static final File INDEX_FILE = Repository.INDEX_FILE;


    public String name;
    public byte[] content;
    public String id;
    public String path;

    public Blob(String name, byte[] content, String file_path) {
        this.name = name;
        this.content = content;
        this.path = file_path;
        this.id = generateBlobId(path, content);
    }

    public void save() {
        File f = Utils.join(BLOB_FOLDER, id);
        Utils.writeObject(f, this);
    }

    public byte[] getContent() {
        return content;
    }

    public String getId() {
        return id;
    }

    public static String generateBlobId(String filePath, byte[] content) {
        return Utils.sha1(filePath, content);
    }
}
