package naqalBuddy.configuration;

import java.util.HashMap;
import naqalBuddy.Base.ReadSystemFiles;

class GetEnvs{  
    private Object modelName;
    private Object temperature;
    private Object contextWindow;



    public GetEnvs(){System.out.println("get of here brotha!");}

    public void setModelName(Object modelName){
        this.modelName = modelName;
    }
    public Object getModelName(){
        return this.modelName;
    }

    public void setTemp(Object temperature){
        this.temperature = temperature;
    }

    public Object getTemp(){
        return temperature;
    }

    public void setContextWindow(Object contextWindow){
        this.contextWindow = contextWindow;
    }
    public Object getContextWindow(){
        return this.contextWindow;
    }


}


public class Config {
    GetEnvs getEnvironments = new GetEnvs();
    ReadSystemFiles readFiles = new ReadSystemFiles();

    public HashMap<String, Object> config(){
        HashMap<String, Object> output = readFiles.systenSettings();
        getEnvironments.setModelName(output.get("ModelName"));
        getEnvironments.setContextWindow(output.get("Context"));

        return output;

    }

    // 

}
