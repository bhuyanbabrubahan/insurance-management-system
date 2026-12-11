package com.ims;


import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

public class ProjectCounter {

    public static void main(String[] args) throws Exception {

        File folder = new File(
        		"D:\\ERP\\STS-Workspace\\insurance-management-system\\src\\main\\java"
        );

        int classes = 0;
        int interfaces = 0;
        int enums = 0;
        int records = 0;

        try (Stream<Path> paths = Files.walk(folder.toPath())) {

            for (Path path : (Iterable<Path>) paths
                    .filter(p -> p.toString().endsWith(".java"))::iterator) {

                String code = Files.readString(path);

                if (code.matches("(?s).*\\benum\\s+\\w+.*"))
                    enums++;

                else if (code.matches("(?s).*\\binterface\\s+\\w+.*"))
                    interfaces++;

                else if (code.matches("(?s).*\\brecord\\s+\\w+.*"))
                    records++;

                else if (code.matches("(?s).*\\bclass\\s+\\w+.*"))
                    classes++;
            }
        }

        System.out.println("Total Classes: " + classes);
        System.out.println("Total Interfaces: " + interfaces);
        System.out.println("Total Enums: " + enums);
        System.out.println("Total Records: " + records);
    }
}
