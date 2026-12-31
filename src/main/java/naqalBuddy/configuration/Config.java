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
    private Object temperature;
    private Object reasoningBudgetTokens;
    private Object stream;
    private Object visionModel;
    private Object url;
    private Object apiKey;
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
     * Sets the stream configuration value.
     *
     * @param stream stream configuration value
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
     * Returns the configured maximum number of generated tokens.
     *
     * @return the configured token limit
     */
    public Object getMaxToken(){
        return this.contextWindow;
    }
    /**
     * Sets the model temperature configuration value.
     *
     * @param temperature model temperature value
     */
    public void setTemperature(Object temperature){
        this.temperature = temperature;
    }
    /**
     * Returns the model temperature configuration value.
     *
     * @return the configured temperature, or {@code null} if unset
     */
    public Object getTemperature(){
        return this.temperature;
    }
    /**
     * Sets the reasoning budget configuration value.
     *
     * @param reasoningBudgetTokens reasoning budget value
     */
    public void setReasoningBudgetTokens(Object reasoningBudgetTokens){
        this.reasoningBudgetTokens = reasoningBudgetTokens;
    }
    /**
     * Returns the reasoning budget configuration value.
     *
     * @return the configured reasoning budget, or {@code null} if unset
     */
    public Object getReasoning_budget_tokens(){
        return this.reasoningBudgetTokens;
    }
    /**
     * Returns the stream configuration value.
     *
     * @return the configured stream value
     */
    public Object getStream(){
        return this.stream;
    }

    /**
     * Sets the configured vision-model identifier.
     *
     * @param visionModel vision-model identifier
     */
    public void setVisionModel(Object visionModel){
        this.visionModel = visionModel;
    }

    /**
     * Returns the configured vision-model identifier.
     *
     * @return the vision-model identifier
     */
    public Object getVisionModel(){
        return this.visionModel;
    }

    /**
     * Returns the configured vision-model identifier.
     *
     * @return the vision-model identifier
     */
    public Object getVisionModelName(){
        return getVisionModel();
    }

    /**
     * Sets the vision-model identifier through the legacy vision alias.
     *
     * @param vision vision-model identifier
     */
    public void setVision(Object vision){
        setVisionModel(vision);
    }

    /**
     * Returns the vision-model identifier through the legacy vision alias.
     *
     * @return the vision-model identifier
     */
    public Object getVision(){
        return getVisionModel();
    }

    /**
     * Sets the configured model API endpoint.
     *
     * @param url model API endpoint
     */
    public void setURL(Object url){
        this.url = url;
    }

    /**
     * Returns the configured model API endpoint.
     *
     * @return the endpoint as a string, or {@code null} if unset
     */
    public String getURL(){
        return this.url == null ? null : this.url.toString();
    }

    /**
     * Sets the API key used to authenticate model requests.
     *
     * @param apiKey API key value
     */
    public void setAPIKEY(Object apiKey) {
        this.apiKey = apiKey;
    }

    /**
     * Returns the API key used to authenticate model requests.
     *
     * @return the configured API key, or {@code null} if unset
     */
    public String getAPIKEY() {
        return this.apiKey == null ? null : this.apiKey.toString();
    }

    /**
     * Sets the model API endpoint through the camel-case alias.
     *
     * @param url model API endpoint
     */
    public void setUrl(Object url){
        setURL(url);
    }

    /**
     * Returns the model API endpoint through the camel-case alias.
     *
     * @return the endpoint as a string, or {@code null} if unset
     */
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

    /**
     * Creates a configuration object and loads settings from disk.
     */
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
            getEnvironments.setTemperature(values.get("temperature"));
            getEnvironments.setReasoningBudgetTokens(values.get("reasoning_budget_tokens"));
            getEnvironments.setStream(values.get("stream"));
            getEnvironments.setContextWindow(values.get("context"));
            getEnvironments.setVisionModel(values.get("visionModel"));
            getEnvironments.setURL(values.get("url"));
            getEnvironments.setAPIKEY(values.get("NAQAL_API_KEY"));

            setModelName(values.get("modelName"));
            setTemperature(values.get("temperature"));
            setReasoningBudgetTokens(values.get("reasoning_budget_tokens"));
            setStream(values.get("stream"));
            setContextWindow(values.get("context"));
            setVisionModel(values.get("visionModel"));
            setURL(values.get("url"));
            setAPIKEY(values.get("NAQAL_API_KEY"));
        }
        return output;

    }

    /**
     * Loads configuration and prints selected values to standard output.
     */
    public void readData(){
        config();
        System.out.println(getEnvironments.getModelName());
        System.out.println(getEnvironments.getMaxToken());
        System.out.println(getEnvironments.getVisionModel());
        System.out.println(getEnvironments.getURL());
    }
}
