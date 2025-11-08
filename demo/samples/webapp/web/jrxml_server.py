#!/usr/bin/env python3
"""
自定义HTTP服务器，用于正确显示JRXML文件内容
"""

import http.server
import socketserver
import os
import mimetypes

class CustomHTTPRequestHandler(http.server.SimpleHTTPRequestHandler):
    def guess_type(self, path):
        """自定义文件类型检测"""
        mimetype, encoding = mimetypes.guess_type(path)

        # 特别处理JRXML文件
        if path.endswith('.jrxml'):
            return 'application/xml', encoding
        if path.endswith('.jsp'):
            return 'text/plain', encoding  # 显示JSP源码而不是执行

        return mimetype, encoding

    def end_headers(self):
        """设置正确的响应头"""
        # 添加XML文件的显示设置
        if self.path.endswith('.jrxml'):
            self.send_header('Content-Type', 'application/xml; charset=utf-8')
            self.send_header('Content-Disposition', 'inline; filename="*.jrxml"')
        elif self.path.endswith('.jsp'):
            self.send_header('Content-Type', 'text/plain; charset=utf-8')
            self.send_header('Content-Disposition', 'inline; filename="*.jsp"')

        # 防止缓存
        self.send_header('Cache-Control', 'no-cache, no-store, must-revalidate')
        self.send_header('Pragma', 'no-cache')
        self.send_header('Expires', '0')

        super().end_headers()

if __name__ == "__main__":
    PORT = 9000

    # 确保MIME类型包含XML
    mimetypes.add_type('application/xml', '.jrxml')
    mimetypes.add_type('text/xml', '.xml')

    print(f"🚀 启动JRXML展示服务器，端口: {PORT}")
    print(f"📄 访问地址: http://localhost:{PORT}/rdl_status.html")
    print(f"📋 JRXML文件: http://localhost:{PORT}/reports/明细科目名称.jrxml")
    print(f"🔧 JSP源码: http://localhost:{PORT}/jsp/viewer.jsp")

    with socketserver.TCPServer(("", PORT), CustomHTTPRequestHandler) as httpd:
        print(f"✅ 服务器正在运行... 按 Ctrl+C 停止")
        try:
            httpd.serve_forever()
        except KeyboardInterrupt:
            print("\n⏹️  服务器已停止")