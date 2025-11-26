package gitlet;

import java.io.Serializable;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class Index implements Serializable {
    // 暂存用于添加的文件：文件名 -> Blob的SHA1
    private Map<String, String> additionArea;

    // 暂存用于删除的文件列表
    private Set<String> removalArea;

    public Index() {
        additionArea = new HashMap<String, String>();
        removalArea = new HashSet<String>();
    }

    public Map<String, String> getAdditionArea() {
        return additionArea;
    }

    public Set<String> getRemovalArea() {
        return removalArea;
    }

    public void save(){
        Utils.writeObject(Repository.INDEX_FILE,this);
    }
}
