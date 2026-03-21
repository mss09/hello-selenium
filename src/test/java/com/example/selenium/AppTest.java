package com.example.selenium;

import java.time.Duration;
import java.util.Arrays;
import java.util.List;

import org.openqa.selenium.By;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.Keys;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import io.github.bonigarcia.wdm.WebDriverManager;
import junit.framework.TestCase;

public class AppTest extends TestCase {

    public void testGoogleSearchOpensSachinWikipedia() {
        WebDriverManager.chromedriver().setup();

        ChromeOptions options = new ChromeOptions();
        options.addArguments("--disable-search-engine-choice-screen");

        WebDriver driver = new ChromeDriver(options);

        try {
            WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(15));

            driver.manage().window().maximize();
            driver.get("https://www.google.com/ncr");

            openGoogleHomeReadyForSearch(driver, wait);

            WebElement searchBox = wait.until(
                ExpectedConditions.visibilityOfElementLocated(By.cssSelector("textarea[name='q'], input[name='q']"))
            );
            searchBox.sendKeys("Sachin Tendulkar");
            searchBox.sendKeys(Keys.ENTER);

            WebElement wikipediaLink = wait.until(
                ExpectedConditions.elementToBeClickable(
                    By.xpath("//a[contains(@href,'wikipedia.org') and .//h3]")
                )
            );
            wikipediaLink.click();

            wait.until(ExpectedConditions.or(
                ExpectedConditions.urlContains("wikipedia.org"),
                ExpectedConditions.titleContains("Sachin Tendulkar")
            ));

            assertTrue(driver.getCurrentUrl().contains("wikipedia.org"));
            assertTrue(driver.getTitle().toLowerCase().contains("sachin tendulkar"));
        } finally {
            driver.quit();
        }
    }

    private void openGoogleHomeReadyForSearch(WebDriver driver, WebDriverWait wait) {
        if (isSearchBoxVisible(driver)) {
            return;
        }

        acceptConsentIfPresent(driver, wait);

        if (isSearchBoxVisible(driver)) {
            return;
        }

        tryConsentInsideIframes(driver, wait);
        wait.until(ExpectedConditions.visibilityOfElementLocated(
            By.cssSelector("textarea[name='q'], input[name='q']")
        ));
    }

    private void acceptConsentIfPresent(WebDriver driver, WebDriverWait wait) {
        List<By> consentButtons = Arrays.asList(
            By.xpath("//button[.//div[normalize-space()='Accept all']]"),
            By.xpath("//button[normalize-space()='Accept all']"),
            By.xpath("//button[normalize-space()='I agree']"),
            By.xpath("//div[@role='button'][normalize-space()='Accept all']"),
            By.xpath("//button[.='Reject all']/preceding::button[1]"),
            By.xpath("//form//button[@type='submit']")
        );

        for (By locator : consentButtons) {
            try {
                WebElement button = wait.until(
                    ExpectedConditions.elementToBeClickable(locator)
                );
                button.click();
                wait.until(ExpectedConditions.or(
                    ExpectedConditions.visibilityOfElementLocated(
                        By.cssSelector("textarea[name='q'], input[name='q']")
                    ),
                    ExpectedConditions.urlContains("google.com")
                ));
                return;
            } catch (TimeoutException ignored) {
                // Try the next known consent button variant.
            }
        }
    }

    private void tryConsentInsideIframes(WebDriver driver, WebDriverWait wait) {
        List<WebElement> iframes = driver.findElements(By.tagName("iframe"));

        for (int i = 0; i < iframes.size(); i++) {
            driver.switchTo().defaultContent();
            driver.switchTo().frame(i);

            acceptConsentIfPresent(driver, new WebDriverWait(driver, Duration.ofSeconds(3)));
            if (isSearchBoxVisible(driver)) {
                driver.switchTo().defaultContent();
                return;
            }
        }

        driver.switchTo().defaultContent();
    }

    private boolean isSearchBoxVisible(WebDriver driver) {
        try {
            WebElement searchBox = driver.findElement(
                By.cssSelector("textarea[name='q'], input[name='q']")
            );
            return searchBox.isDisplayed();
        } catch (NoSuchElementException ignored) {
            return false;
        }
    }
}
