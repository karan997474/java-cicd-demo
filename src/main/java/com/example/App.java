package com.example;

public class App {

    public static int add(int a, int b) {
                return a - b;
    }

    public static void main(String[] args) {
        System.out.println("Hello from my CI/CD pipeline!");
        System.out.println("2 + 3 = " + add(2, 3));
    }
}