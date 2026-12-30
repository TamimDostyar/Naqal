package naqalBuddy.Base;

import java.io.File;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
public class Base {
    

    public String rootDir(){
        return Paths.get(".").toAbsolutePath().normalize().toString();
    }
    public String skillDir(){
        String rootDirectory = rootDir();
        String pathToSkill = rootDirectory + "/skills/";
        return pathToSkill;
    }


    public HashMap<String, Object> stringToJson(String data){


        HashMap<String, Object> output = new HashMap<>();
        if (data.length() < 1){
            output.put("status", "failed. data needs to be more than 1 token at least");
        }
        try {
            ObjectMapper mapper = new ObjectMapper();
            mapper.readValue(
                data, 
                new TypeReference<HashMap<String, Object>>() {}
            );
        }   
        catch (Exception e){
            output.put("Reference error is as", e.toString());
        }

        return output;
    }

}
