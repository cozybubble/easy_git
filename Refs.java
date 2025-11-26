package gitlet;

import java.io.File;
import java.io.Serializable;

public class Refs implements Serializable {
    static final File REFS_HEADS_FOLDER=Repository.HEADS_DIR;

    /** current commit id of this refs */
    public String cur_commit_id;
    public String ref_name;

    public Refs(String cur_commit_id, String ref_name){
        this.cur_commit_id=cur_commit_id;
        this.ref_name=ref_name;
    }


}
