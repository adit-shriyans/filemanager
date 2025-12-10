package com.example.filesystem;

import java.nio.charset.StandardCharsets;
import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        FileSystem fs = new FileSystem();

        fs.mkdir("docs");
        fs.touch("docs/readme.txt", "Hello FS".getBytes(StandardCharsets.UTF_8));
        fs.mkdir("images");
        fs.copy("docs", "docs-copy");
        fs.move("docs-copy", "archive");
        fs.cd("docs");

        System.out.println("Current path: " + String.join("/", fs.pwd()));

        fs.del("/archive");
        System.out.println("Cleanup done.");

        System.out.println("--- entering interactive mode (type 'exit' to quit) ---");
        try (Scanner scanner = new Scanner(System.in, StandardCharsets.UTF_8)) {
            new FileSystemCli(fs, scanner).run();
        }
    }
}

