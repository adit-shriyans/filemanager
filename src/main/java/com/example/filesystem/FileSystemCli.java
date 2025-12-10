package com.example.filesystem;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Simple interactive CLI for the in-memory FileSystem.
 */
public class FileSystemCli implements Runnable {
    private final FileSystem fs;
    private final Scanner scanner;

    public FileSystemCli(FileSystem fs, Scanner scanner) {
        this.fs = fs;
        this.scanner = scanner;
    }

    @Override
    public void run() {
        printHelp();
        while (true) {
            System.out.print(prompt());
            if (!scanner.hasNextLine()) {
                break;
            }
            String line = scanner.nextLine().trim();
            if (line.isEmpty()) {
                continue;
            }
            if ("exit".equalsIgnoreCase(line) || "quit".equalsIgnoreCase(line)) {
                break;
            }
            handle(line);
        }
        System.out.println("bye.");
    }

    private String prompt() {
        return "/" + String.join("/", fs.pwd()) + " $ ";
    }

    private void handle(String line) {
        List<String> parts = tokenize(line);
        if (parts.isEmpty()) {
            return;
        }
        String cmd = parts.get(0);
        List<String> args = parts.subList(1, parts.size());
        try {
            switch (cmd) {
                case "help" -> printHelp();
                case "pwd" -> System.out.println(String.join("/", fs.pwd()));
                case "ls" -> ls();
                case "read" -> requireArgs(cmd, args, 1, () -> read(args.get(0)));
                case "cd" -> requireArgs(cmd, args, 1, () -> fs.cd(args.get(0)));
                case "mkdir" -> requireArgs(cmd, args, 1, () -> fs.mkdir(args.get(0)));
                case "touch" -> requireArgs(cmd, args, 1, () -> fs.touch(args.get(0)));
                case "write" -> requireArgs(cmd, args, 2, () -> fs.write(args.get(0), args.get(1)));
                case "append" -> requireArgs(cmd, args, 2, () -> fs.append(args.get(0), args.get(1)));
                case "rm" -> requireArgs(cmd, args, 1, () -> fs.del(args.get(0)));
                case "mv" -> requireArgs(cmd, args, 2, () -> fs.move(args.get(0), args.get(1)));
                case "cp" -> requireArgs(cmd, args, 2, () -> fs.copy(args.get(0), args.get(1)));
                default -> System.out.println("unknown command: " + cmd);
            }
        } catch (Exception ex) {
            System.out.println("error: " + ex.getMessage());
        }
    }

    private void ls() {
        fs.getCurrent().getChildren().forEach(child -> {
            String suffix = child.isDirectory() ? "/" : "";
            System.out.println(child.getName() + suffix);
        });
    }

    private void read(String path) {
        byte[] data = fs.readFile(path);
        System.out.println(new String(data, StandardCharsets.UTF_8));
    }

    private void requireArgs(String cmd, List<String> args, int expected, Runnable action) {
        if (args.size() < expected) {
            System.out.println("usage: " + cmd + " " + "arg".repeat(expected));
            return;
        }
        action.run();
    }

    private void printHelp() {
        System.out.println("commands: help, pwd, ls, read <path>, cd <path>, mkdir <path>, touch <path>, write <path> \"text\", append <path> \"text\", rm <path>, mv <src> <dst>, cp <src> <dst>, exit");
    }

    private List<String> tokenize(String line) {
        List<String> tokens = new ArrayList<>();
        Matcher matcher = Pattern.compile("\"([^\"]*)\"|(\\S+)").matcher(line);
        while (matcher.find()) {
            if (matcher.group(1) != null) {
                tokens.add(matcher.group(1));
            } else {
                tokens.add(matcher.group(2));
            }
        }
        return tokens;
    }
}

