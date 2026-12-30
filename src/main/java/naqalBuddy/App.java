package naqalBuddy;


import naqalBuddy.Base.ReadSystemFiles;
import naqalBuddy.configuration.Config;
public class App{
    public static void main(String[] args) {
        Config configuration = new Config();
        ReadSystemFiles readFiles = new ReadSystemFiles();

        readFiles.readPaths();
        configuration.readData();
        System.out.println("hello world");
    }
}