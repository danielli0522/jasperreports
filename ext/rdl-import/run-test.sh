#!/bin/bash

# RDL Import Test Runner Script

echo "======================================================================"
echo "  RDL Import Extension - Test Runner"
echo "======================================================================"
echo ""

# Set Maven PATH
export PATH="/Users/lshl124/Downloads/apache-maven-3.9.11/bin:/opt/homebrew/bin:$PATH"

# Change to rdl-import directory
cd "$(dirname "$0")"

echo "[1/2] Compiling RDL Import Extension..."
mvn clean compile

if [ $? -ne 0 ]; then
    echo ""
    echo "❌ Compilation failed! Please fix errors above."
    exit 1
fi

echo ""
echo "[2/2] Running Simple Detail Report Test..."
echo ""

mvn exec:java \
    -Dexec.mainClass="net.sf.jasperreports.rdl.SimpleDetailReportTest" \
    -Dexec.classpathScope="compile"

if [ $? -eq 0 ]; then
    echo ""
    echo "======================================================================"
    echo "  ✅ Test completed successfully!"
    echo "======================================================================"
else
    echo ""
    echo "❌ Test failed! Check errors above."
    exit 1
fi
