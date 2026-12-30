package naqalBuddy.configuration;

import java.util.HashMap;
import java.util.Map;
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
        Object settings = output.get("NaqalSettings");
        if (settings instanceof Map<?, ?>) {
            Map<?, ?> values = (Map<?, ?>) settings;
            getEnvironments.setModelName(values.get("ModelName"));
            getEnvironments.setTemp(values.get("Temp"));
            getEnvironments.setContextWindow(values.get("Context"));
        }
        return output;

    }

    public void readData(){
        config();
        System.out.println(getEnvironments.getModelName());
        System.out.println(getEnvironments.getContextWindow());
    }
}
