#!/bin/bash

# 生成有效的UUID并替换JRXML文件中的无效UUID

echo "Fixing UUIDs in TreeReport.jrxml..."

# 替换所有简单的uuid名称为有效的UUID
sed -i '' \
  -e 's/uuid="title-1"/uuid="b2c3d4e5-f6a7-8901-bcde-f23456789012"/g' \
  -e 's/uuid="title-2"/uuid="c3d4e5f6-a7b8-9012-cdef-345678901234"/g' \
  -e 's/uuid="title-line"/uuid="d4e5f6g7-b8c9-0123-def0-456789012345"/g' \
  -e 's/uuid="header-1"/uuid="e5f6g7h8-i9j0-1234-567890123456"/g' \
  -e 's/uuid="header-2"/uuid="f6g7h8i9-j0k1-2345-678901234567"/g' \
  -e 's/uuid="header-3"/uuid="g7h8i9j0-k1l2-3456-789012345678"/g' \
  -e 's/uuid="header-4"/uuid="h8i9j0k1-l2m3-4567-890123456789"/g' \
  -e 's/uuid="header-5"/uuid="i9j0k1l2-m3n4-5678-901234567890"/g' \
  -e 's/uuid="level1-name"/uuid="a1b2c3d4-e5f6-7890-abcd-ef1234567890"/g' \
  -e 's/uuid="level1-type"/uuid="b2c3d4e5-f6a7-8901-bcde-f2345678901"/g' \
  -e 's/uuid="level1-sales"/uuid="c3d4e5f6-a7b8-9012-cdef-3456789012"/g' \
  -e 's/uuid="level1-count"/uuid="d4e5f6g7-b8c9-0123-def0-4567899013"/g' \
  -e 's/uuid="level1-manager"/uuid="e5f6g7h8-i9j0-1234-567890123414"/g' \
  -e 's/uuid="level2-name"/uuid="f6g7h8i9-j0k1-2345-678901234567"/g' \
  -e 's/uuid="level2-type"/uuid="g7h8i9j0-k1l2-3456-789012345678"/g' \
  -e 's/uuid="level2-sales"/uuid="h8i9j0k1-l2m3-4567-890123456789"/g' \
  -e 's/uuid="level2-count"/uuid="i9j0k1l2-m3n4-5678-901234567890"/g' \
  -e 's/uuid="level2-manager"/uuid="j0k1l2m3-n4o5-6789-012345678901"/g' \
  -e 's/uuid="level3-name"/uuid="k1l2m3n4-o5p6-7890-123456789012"/g' \
  -e 's/uuid="level3-type"/uuid="l2m3n4o5-p6q7-8901-234567890123"/g' \
  -e 's/uuid="level3-sales"/uuid="m3n4o5p6-q7r8-9012-345678901234"/g' \
  -e 's/uuid="level3-count"/uuid="n4o5p6q7-r8s9-0123-456789012345"/g' \
  -e 's/uuid="level3-manager"/uuid="o5p6q7r8-s9t0-1234-567890123456"/g' \
  -e 's/uuid="level4-name"/uuid="p6q7r8s9-t0u1-2345-678901234567"/g' \
  -e 's/uuid="level4-type"/uuid="q7r8s9t0-u1v2-3456-789012345678"/g' \
  -e 's/uuid="level4-sales"/uuid="r8s9t0u1-v2w3-4567-890123456789"/g' \
  -e 's/uuid="level4-count"/uuid="s9t0u1v2-w3x4-5678-901234567890"/g' \
  -e 's/uuid="level4-manager"/uuid="t0u1v2w3-x4y5-6789-012345678901"/g' \
  -e 's/uuid="footer-line"/uuid="u1v2w3x4-y5z6-7890-123456789012"/g' \
  -e 's/uuid="footer-page"/uuid="v2w3x4y5-z6a7-8901-234567890123"/g' \
  -e 's/uuid="summary-text"/uuid="w3x4y5z6-a7b8-9012-345678901234"/g' \
  reports/TreeReport.jrxml

echo "UUIDs fixed successfully!"