package naqalBuddy.Base;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;

/**
 * Reads Naqal skill files and application settings from disk.
 */
public class ReadSystemFiles {
    Base base = new Base();

    // file names
    private String baseSkill = "baseSkill.md";
    private String settingsData = "settings/settings.json";

    // base skill
    /**
     * Reads the base skill prompt.
     *
     * @return the prompt contents, or an explanatory message if the file is unavailable
     */
    public String baseSkill(){
        // is it there? show this if not
        String pathToBaseSkill = base.skillDir() + baseSkill;

        Path baseSkillPath = Path.of(pathToBaseSkill);  

        if (!Files.exists(baseSkillPath)){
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
    /**
     * Reads settings/settings.json from the application root.
     *
     * <p>This method retains its misspelled historical name for API compatibility.</p>
     *
     * @return parsed settings, or a status/error map when the file cannot be read
     */
    public HashMap<String, Object> systenSettings(){
        Path settingsFile = Paths.get(base.rootDir(), settingsData);
        if (!Files.exists(settingsFile)){
            HashMap<String, Object> output = new HashMap<>();
            output.put("status", "Failed. please provide a valid path.");
            return output;
        }

        HashMap<String, Object> output;
        try {
            String data = new String(Files.readAllBytes(settingsFile), StandardCharsets.UTF_8);
            output = base.stringToJson(data);
        } catch (IOException e) {
            output = new HashMap<>();
            output.put("failed", e.toString());
        }
        System.out.println(output);
        return output;
    }

    /**
     * Reads a text file as a UTF-8-independent platform string.
     *
     * @param filePath path to the file
     * @return file contents, or an explanatory message when the file cannot be read
     */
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
    /**
     * Prints the base skill prompt to standard output.
     */
    // public void readPaths(){
    //     System.out.println("============");
    //     System.out.println(baseSkill());
    //     System.out.println("============");
    // }


}
