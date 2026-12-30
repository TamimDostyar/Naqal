package naqalBuddy.Base;

import java.nio.file.Paths;
import java.util.HashMap;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Provides shared path and JSON conversion helpers for Naqal.
 */
public class Base {
    
    /**
     * Returns the application's absolute working-directory root.
     *
     * @return the normalized root directory followed by a path separator
     */
    public String rootDir(){
        return Paths.get(".").toAbsolutePath().normalize().toString() + "/";
    }
    /**
     * Returns the directory containing Naqal skill files.
     *
     * @return the absolute path to the {@code skills} directory
     */
    public String skillDir(){
        String rootDirectory = rootDir();
        String pathToSkill = rootDirectory + "skills/";
        return pathToSkill;
    }


    /**
     * Parses JSON text into a string-keyed map.
     *
     * @param data JSON text to parse
     * @return parsed values, or an error map when the input is empty or invalid
     */
    public HashMap<String, Object> stringToJson(String data){
        HashMap<String, Object> output = new HashMap<>();
        ObjectMapper mapper = new ObjectMapper();
        mapper.configure(JsonParser.Feature.ALLOW_COMMENTS, true);
        if (data == null || data.trim().isEmpty()){
            output.put("status", "failed. data needs to be more than 1 token at least");
            return output;
        }

        try {
            return mapper.readValue(data, new TypeReference<HashMap<String, Object>>() {});
        }   
        catch (Exception e){
            output.put("failed", e.toString());
        }
        return output;
    }

}
