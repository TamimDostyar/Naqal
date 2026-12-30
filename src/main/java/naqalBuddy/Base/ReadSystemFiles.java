package naqalBuddy.Base;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;

public class ReadSystemFiles {
    Base base = new Base();

    // file names
    private String baseSkill = "baseSkill.md";
    private String settingsData = "settings.json";

    // base skill
    public String baseSkill(){
        // is it there? show this if not
        String pathToBaseSkill = base.skillDir() + baseSkill;

        Path baseSkillPath = Path.of(pathToBaseSkill);  

        if (!Files.exists(baseSkillPath)){
            System.out.println("file is not there ma boi");
            return "baseSkill is not found";
        }

        try {
            // its there? show this
            BufferedReader reader = new BufferedReader(new FileReader(pathToBaseSkill));
            String line;
            StringBuilder content = new StringBuilder();
            while ((line = reader.readLine()) != null){
                content.append(line);
            }
            reader.close();
            return content.toString();

        } catch (IOException e){
            System.out.println(e.toString());
            return e.toString();
        }
    }

    // json settings
    public HashMap<String, Object> systenSettings(){
        String settingsFile = base.rootDir() + settingsData;
        HashMap<String, Object> output = base.stringToJson(settingsFile);

        if (!Files.exists(Path.of(settingsFile))){
            output.put("status", "Failed. please provide a valid path.");
        }
        return output;
    }

    public String readFile(String filePath){

        if (!Files.exists(Path.of(filePath))){
            return filePath + "does not exist";
        }


        // BufferedReader readContent = new BufferedReader();
        try (BufferedReader reader = new BufferedReader(new FileReader(filePath))){
            StringBuilder content = new StringBuilder();
            
            String line;
            while ((line = reader.readLine()) != null){
                content.append(line);
            }
            reader.close();
            return content.toString();

        } catch (IOException e){
            return e.toString();
        }
    }
    public void readPaths(){
        System.out.println("============");
        System.out.println(baseSkill());
        System.out.println("============");
    }


}
