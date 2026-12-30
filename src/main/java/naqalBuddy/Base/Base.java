package naqalBuddy.Base;

import java.nio.file.Paths;
import java.util.HashMap;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

public class Base {
    

    public String rootDir(){
        return Paths.get(".").toAbsolutePath().normalize().toString() + "/";
    }
    public String skillDir(){
        String rootDirectory = rootDir();
        String pathToSkill = rootDirectory + "skills/";
        return pathToSkill;
    }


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
