package xyz.email2trip.sample;

import edu.stanford.nlp.pipeline.StanfordCoreNLP;

import java.io.IOException;

/**
 * App for testing if Maven distribution is working properly
 * https://github.com/stanfordnlp/CoreNLP/blob/main/examples/sample-maven-project/src/main/java/edu/stanford/nlp/StanfordCoreNLPEnglishTestApp.java
 */
public class StanfordCoreNLPEnglishTestApp {

    public static void main(String[] args) throws IOException {
        String[] englishArgs = new String[]{
                "-file", "src/main/resources/sample/sample-english.txt",
                "-outputFormat", "text",
                "-props", "sample/english.properties",
                "-outputDirectory", "output/sample"};
        StanfordCoreNLP.main(englishArgs);
    }

}