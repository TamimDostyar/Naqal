package naqalBuddy.services.api;

import java.util.HashMap;


// we call the base class
class Base{

    // true means yes and false mmeans nope
    public boolean isModelsAvailable(){
        return true;
    }

    public boolean isVisionWorking(){
        return true;
    }

    // here we combine both vision and local

    public HashMap<String, String> mergeWithVision(){
        HashMap<String, String> output = new HashMap<>();
        return output;
    }



}   

public class Generative{

    public HashMap<String, String> systemReader(){
        HashMap<String, String> output = new HashMap<>();
        return output;
    }


}