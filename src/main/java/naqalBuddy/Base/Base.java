package naqalBuddy.Base;

import java.nio.file.Paths;

public class Base {
    

    public String rootDir(){
        return Paths.get(".").toAbsolutePath().normalize().toString();
    }
    public String skillDir(){
        String rootDirectory = rootDir();
        String pathToSkill = rootDirectory + "/skills/";
        return pathToSkill;
    }


}
