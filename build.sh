#!/bin/bash

# PillarOfFortune Build Script
echo "Building PillarOfFortune plugin..."

# Check if Maven is installed
if ! command -v mvn &> /dev/null; then
    echo "Error: Maven is not installed. Please install Maven to build this plugin."
    exit 1
fi

# Clean and compile
echo "Cleaning previous builds..."
mvn clean

echo "Compiling and packaging plugin..."
mvn package

# Check if build was successful
if [ $? -eq 0 ]; then
    echo "Build successful! Plugin JAR created in target/ directory."
    echo "You can find the plugin at: target/pillaroffurtune-1.0.0.jar"
    echo ""
    echo "Installation instructions:"
    echo "1. Copy the JAR file to your server's plugins/ directory"
    echo "2. Install Citizens plugin (required dependency)"
    echo "3. Restart your server"
    echo "4. Configure the plugin in plugins/PillarOfFortune/config.yml"
    echo "5. Set lobby location with /pof setlobby"
    echo "6. Create NPCs with /pof npc add <mode>"
else
    echo "Build failed! Please check the error messages above."
    exit 1
fi
