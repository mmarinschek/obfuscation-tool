package io.github.mmarinschek.obfuscation;

import java.util.logging.Logger;

public interface ObfuscationProgressMonitor {

    Logger logger = Logger.getLogger(ObfuscationProgressMonitor.class.getName());

    void obfuscationStarted();
    void fileContentRead();
    void filePreprocessed(String fileName);
    void obfuscatedFile(String fileName);
    void obfuscationFinished();

    static ObfuscationProgressMonitor doNothing() {
        return new ObfuscationProgressMonitor() {
            @Override
            public void obfuscationStarted() {
            }

            @Override
            public void fileContentRead() {

            }

            @Override
            public void filePreprocessed(String fileName) {
            }

            @Override
            public void obfuscatedFile(String fileName) {
            }

            @Override
            public void obfuscationFinished() {
            }
        };
    }

    @SuppressWarnings("unused")
    static ObfuscationProgressMonitor log() {
        return new ObfuscationProgressMonitor() {

            @Override
            public void obfuscationStarted() {
                logger.warning("Obfuscation started");
            }
            @Override
            public void fileContentRead() {
                logger.warning("File content read");
            }

            @Override
            public void filePreprocessed(String fileName) {
                logger.warning("File preprocessed: " + fileName);
            }

            @Override
            public void obfuscatedFile(String fileName) {
                logger.warning("File obfuscated: " + fileName);
            }

            @Override
            public void obfuscationFinished() {
                logger.warning("Obfuscation finished");
            }

        };
    }
}
