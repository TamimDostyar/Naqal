package naqalBuddy.configuration;

import java.util.HashMap;
import java.util.Map;
import naqalBuddy.Base.ReadSystemFiles;

/**
 * Holds environment values loaded from settings/settings.json.
 */
class GetEnvs {
    private Object modelName;
    private Object temperature;
    private Object contextWindow;

    /**
     * Creates an empty environment-value holder.
     */
    public GetEnvs(){System.out.println("get of here brotha!");}

    /**
     * Sets the display model name.
     *
     * @param modelName model name value
     */
    public void setModelName(Object modelName){
        this.modelName = modelName;
    }
    /**
     * Returns the display model name.
     *
     * @return the configured model name
     */
    public Object getModelName(){
        return this.modelName;
    }

    /**
     * Sets the streaming configuration value.
     *
     * @param temperature streaming value
     */
    public void setTemp(Object temperature){
        this.temperature = temperature;
    }

    /**
     * Returns the streaming configuration value.
     *
     * @return the configured streaming value
     */
    public Object getTemp(){
        return temperature;
    }

    /**
     * Sets the context-window configuration value.
     *
     * @param contextWindow context-window value
     */
    public void setContextWindow(Object contextWindow){
        this.contextWindow = contextWindow;
    }
    /**
     * Returns the context-window configuration value.
     *
     * @return the configured context-window value
     */
    public Object getContextWindow(){
        return this.contextWindow;
    }


}
/**
 * Reads and exposes Naqal application configuration.
 */
public class Config extends GetEnvs{
    GetEnvs getEnvironments = new GetEnvs();
    ReadSystemFiles readFiles = new ReadSystemFiles();

    /**
     * Reads settings and populates the environment-value holder.
     *
     * @return the complete settings map
     */
    public HashMap<String, Object> config(){
        HashMap<String, Object> output = readFiles.systenSettings();
        Object settings = output.get("NaqalSettings");
        if (settings instanceof Map<?, ?>) {
            Map<?, ?> values = (Map<?, ?>) settings;
            getEnvironments.setModelName(values.get("modelName"));
            getEnvironments.setTemp(values.get("stream"));
            getEnvironments.setContextWindow(values.get("context"));
        }
        return output;

    }

    /**
     * Loads configuration and prints selected values to standard output.
     */
    public void readData(){
        config();
        System.out.println(getEnvironments.getModelName());
        System.out.println(getEnvironments.getContextWindow());
    }
}
