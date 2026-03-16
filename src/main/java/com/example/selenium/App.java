package com.example.selenium;

import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;

public class App {
    public static void main(String[] args) {

        WebDriver driver = new ChromeDriver();

        driver.get("https://www.eternz.com");

        System.out.println("Title:"+driver.getTitle());

        driver.quit();
    }
}