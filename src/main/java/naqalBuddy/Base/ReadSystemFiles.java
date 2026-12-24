package naqalBuddy.Base;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.nio.Buffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;


public class ReadSystemFiles {

    private String rootFolder = Paths.get(".").toAbsolutePath().normalize().toString();
    private String pathToSkills = rootFolder + "/skills/";
    private String pathToBaseSkill = pathToSkills + "baseSkill.md";


    public String baseSkill(){
        // is it there? show this if not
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
        System.out.println(pathToSkills);
        System.out.println(rootFolder);
        System.out.println("============");
        System.out.println(baseSkill());
        System.out.println("============");
    }


}
