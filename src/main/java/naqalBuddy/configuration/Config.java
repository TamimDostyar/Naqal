package naqalBuddy.configuration;

import java.util.HashMap;
import java.util.Map;
import naqalBuddy.Base.ReadSystemFiles;

/**
 * Holds environment values loaded from settings/settings.json.
 */
class GetEnvs {
    private Object modelName;
    private Object contextWindow;
    private Object stream;
    private Object visionModel;
    private Object url;
    /**
     * Creates an empty environment-value holder.
     */
    public GetEnvs(){}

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
     * Sets the max_token configuration value.
     *
     * @param max token context-window value
     */
    public void setStream(Object stream){
        this.stream = stream;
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
    public Object max_token(){
        return this.contextWindow;
    }
    /**
     * Returns thes stream configuration value.
     *
     * @return the configured stream value
     */
    public Object getStream(){
        return this.stream;
    }

    public void setVisionModel(Object visionModel){
        this.visionModel = visionModel;
    }

    public Object getVisionModel(){
        return this.visionModel;
    }

    public Object getVisionModelName(){
        return getVisionModel();
    }

    public void setVision(Object vision){
        setVisionModel(vision);
    }

    public Object getVision(){
        return getVisionModel();
    }

    public void setURL(Object url){
        this.url = url;
    }

    public String getURL(){
        return this.url == null ? null : this.url.toString();
    }

    public void setUrl(Object url){
        setURL(url);
    }

    public String getUrl(){
        return getURL();
    }

}
/**
 * Reads and exposes Naqal application configuration.
 */
public class Config extends GetEnvs{
    GetEnvs getEnvironments = new GetEnvs();
    ReadSystemFiles readFiles = new ReadSystemFiles();

    public Config(){
        config();
    }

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
            // getEnvironments.setTemp(values.get("stream"));
            getEnvironments.setStream(values.get("stream"));
            getEnvironments.setContextWindow(values.get("context"));
            getEnvironments.setVisionModel(values.get("visionModel"));
            getEnvironments.setURL(values.get("url"));

            setModelName(values.get("modelName"));
            setStream(values.get("stream"));
            setContextWindow(values.get("context"));
            setVisionModel(values.get("visionModel"));
            setURL(values.get("url"));
        }
        return output;

    }

    /**
     * Loads configuration and prints selected values to standard output.
     */
    public void readData(){
        config();
        System.out.println(getEnvironments.getModelName());
        System.out.println(getEnvironments.max_token());
        System.out.println(getEnvironments.getVisionModel());
        System.out.println(getEnvironments.getURL());
    }
}
