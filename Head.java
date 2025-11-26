package gitlet;

import java.io.File;
import java.io.Serializable;

public class Head implements Serializable {
    final static File REFS_HEADS_FOLDER = Repository.REFS_DIR;
    static final File HEAD_FILE = Repository.HEAD_FILE;

    /**
     * current ref file
     */
    File cur_ref_file;

    public Head() {
        cur_ref_file = Repository.MASTER_FILE;
    }

    public void save() {
        Utils.writeObject(HEAD_FILE, this);
    }
}
