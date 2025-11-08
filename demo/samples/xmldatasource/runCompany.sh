#!/bin/bash

# Set environment
export JAVA_HOME="/Users/lshl124/Library/Java/JavaVirtualMachines/corretto-1.8.0_462/Contents/Home"
export PATH="$JAVA_HOME/bin:$PATH"

echo "==========================================="
echo "  公司组织架构树状报表生成示例"
echo "  公司 → 部门 → 员工 → 项目 (4层)"
echo "==========================================="
echo

# Build classpath
CP="target/classes"
CP="$CP:../../../core/target/classes"
CP="$CP:../../../ext/target/classes"
for jar in ../../../lib/*.jar; do
    CP="$CP:$jar"
done

# Run CompanyApp
java -cp "$CP" CompanyApp
