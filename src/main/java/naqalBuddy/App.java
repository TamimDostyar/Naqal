package naqalBuddy;


import naqalBuddy.Base.ReadSystemFiles;

public class App{
    public static void main(String[] args) {
        ReadSystemFiles readFiles = new ReadSystemFiles();

        readFiles.readPaths();
        System.out.println("hello world");
    }
}