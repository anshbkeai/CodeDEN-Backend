package com.leetcode.leetcode.JudgeService;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileAttribute;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.concurrent.TimeUnit;

import org.springframework.stereotype.Service;

import com.leetcode.leetcode.Core.Pojo.Enums.Language;

import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
public class CoderExecutorService {

    public CoderExecutorService() {

    }

    FileAttribute<?> attr = PosixFilePermissions.asFileAttribute(
        PosixFilePermissions.fromString("rwxr-x---")
    );


    public  String  runCode(Language  language,  String  code,String input, String submissionId) throws IOException {
        String  filename   = "Main." + getFilextension(language);
        //saveFile(filename, code);
        Path path = createDrirectory(filename, code, input, submissionId);
        String[]  runcommand   =  getDockerCommandByLanguage(language,path);

        return  executeCommand(runcommand, path);
    }

    private  String executeCommand(String[]  command, Path path) {
         StringBuilder  sb  =  new  StringBuilder();
        try { //  this  we  cna  hvae  about  to  create the   Sandbox an  rjn  that  code
            log.info(command.toString());

            ProcessBuilder pb = new ProcessBuilder(command);
            
            // Redirect error stream so we can catch compilation errors
            pb.redirectErrorStream(true); 
            Process process = pb.start();

            // 4. TLE (Time Limit Exceeded) ENFORCEMENT
            boolean finishedInTime = process.waitFor(5, TimeUnit.SECONDS);
            
            if (!finishedInTime) {
                process.destroyForcibly();
                return "TLE: Time Limit Exceeded";
            }

            // 5. CAPTURE OUTPUT
            BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
            StringBuilder output = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                output.append(line).append("\n");
            }

            return output.toString().trim();
            
            
        }
        catch(Exception  e) {

        }
        finally {
            deleteDirectory(path.toFile());
        }
       // System.out.println(sb.toString());
       log.info("FInal  Output  recived"+sb.toString());
       return  sb.toString().trim();
    }

    private  String getFilextension(Language language ){
        switch (language) {
            case Java:
                return "java";
            case Cpp:
                return "cpp";
            case  Python:
                return "py";
            case JavaScript:
                return "js";
            default:
                return ".txt";
        }
    }
   
    private  Path  createDrirectory(String  filename  ,String  code, String input , String submissionId) throws IOException {
        Path tempDir = Files.createTempDirectory("submission_"+submissionId , attr);
        File sourceFile = new File(tempDir.toFile(), filename);
        Files.writeString(sourceFile.toPath(), code);
            
        File inputFile = new File(tempDir.toFile(), "input.txt");
        Files.writeString(inputFile.toPath(), input);
        
        return tempDir;
    }

    private String[] getDockerCommandByLanguage(Language language , Path path) {
        String[] javaCommand = {
                "docker", "run", "--rm",             // --rm means delete container immediately after running
                "--network", "none",                 // SECURITY: No internet access for the user's code
                "--memory", "256m",                  // SECURITY: Max 256MB RAM (prevents fork bombs/OOM)
                "--cpus", "0.5",                     // SECURITY: Max half a CPU core
                "-v", path.toAbsolutePath() + ":/app", // Mount the temp dir
                "-w", "/app",                        // Set working directory to /app
                "eclipse-temurin:17-jdk",                 // Use a tiny, fast Java image
                "sh", "-c", "javac Main.java && java Main < input.txt" // Compile and run, feeding input.txt
            };

        String[] pythonCommand = {
            "docker", "run", "--rm",
            "--network", "none",
            "--memory", "128m",
            "--cpus", "0.5",
            "-v", path.toAbsolutePath() + ":/app",
            "-w", "/app",
            "python:3.12-alpine",
            "sh", "-c",
            "python Main.py < input.txt"
        };
        String[] cppCommand = {
            "docker", "run", "--rm",
            "--network", "none",
            "--memory", "128m",
            "--cpus", "0.5",
            "-v", path.toAbsolutePath() + ":/app",
            "-w", "/app",
            "gcc:13",
            "sh", "-c",
            "g++ Main.cpp -o Main && ./Main < input.txt"
        };
        String[] jsCommand = {
            "docker", "run", "--rm",
            "--network", "none",
            "--memory", "128m",
            "--cpus", "0.5",
            "-v", path.toAbsolutePath() + ":/app",
            "-w", "/app",
            "node:20-alpine",
            "sh", "-c",
            "node Main.js < input.txt"
        };

       switch (language) {
        case Java:
                return javaCommand;
            case Cpp:
                return cppCommand;
            case  Python:
                return pythonCommand;
            case JavaScript:
                return jsCommand;
            default:
                return new String[]{".txt"};
       }
    }

    private void deleteDirectory(File directoryToBeDeleted) {
        File[] allContents = directoryToBeDeleted.listFiles();
        if (allContents != null) {
            for (File file : allContents) {
                deleteDirectory(file);
            }
        }
        directoryToBeDeleted.delete();
    }
}
