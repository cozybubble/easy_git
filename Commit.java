package gitlet;

// TODO: any imports you need here

import java.io.File;
import java.io.Serializable;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Represents a gitlet commit object.
 *  TODO: It's a good idea to give a description here of what else this Class
 *  does at a high level.
 *
 * @author TODO
 */
public class Commit implements Serializable {
    /**
     * TODO: add instance variables here.
     *
     * List all instance variables of the Commit class here with a useful
     * comment above them describing what that variable represents and how that
     * variable is used. We've provided one example for `message`.
     */

    /**
     * date format
     */
    static final DateFormat dateFormat = new SimpleDateFormat("EEE MMM d HH:mm:ss yyyy Z", Locale.US);
    static final File COMMIT_FOLDER = Repository.COMMIT_DIR;


    /**
     * The message of this Commit.
     */
    private String message;
    private Date timestamp;
    private String parent;
    private String id;
    private Map<String, String> file2blob;

    /* TODO: fill in the rest of this class. */
    public Commit() {
        this.message = "initial commit";
        this.parent = null;
        this.timestamp = new Date(0);
        this.file2blob = new HashMap<>();
        // 修复：处理 parent 为 null 的情况
        String parentStr = (parent == null) ? "null" : parent;
        this.id = Utils.sha1(dateFormat.format(timestamp), message, parentStr, file2blob.toString());
    }


    public Commit(String message, String parent, Map<String, String> file2blob) {
        this.message = message;
        this.parent = parent;
        this.timestamp = new Date(0);
        this.file2blob = file2blob;
        this.id = Utils.sha1(dateFormat.format(timestamp), message, parent, file2blob.toString());
    }

    public String getId() {
        return id;
    }

    public Map<String, String> getFile2blob() {
        return file2blob;
    }

    public String getParent() {
        return parent;
    }

    /**
     * check if same blob in commit
     */
    public Boolean has_same_blob(Blob b) {
        return file2blob.containsValue(b.id);
    }

    public void save() {
        File f = Utils.join(COMMIT_FOLDER, id);
        Utils.writeObject(f, this);
    }

    @Override
    public String toString() {
        return String.format("===\ncommit %s\nDate: %s\n%s\n\n", id, dateFormat.format(timestamp), message);
    }
}
