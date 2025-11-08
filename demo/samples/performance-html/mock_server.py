#!/usr/bin/env python3
"""
Mock server for JasperReports Performance Testing
Simulates the backend API endpoints for testing purposes
"""

import http.server
import socketserver
import json
import time
import threading
from urllib.parse import urlparse, parse_qs
import random

class MockPerformanceHandler(http.server.SimpleHTTPRequestHandler):
    def do_GET(self):
        parsed_path = urlparse(self.path)

        # Serve static files
        if parsed_path.path.startswith('/api/'):
            self.handle_api_request(parsed_path)
        else:
            # Serve static files normally
            super().do_GET()

    def do_POST(self):
        parsed_path = urlparse(self.path)

        if parsed_path.path.startswith('/api/'):
            self.handle_api_request(parsed_path, is_post=True)
        else:
            self.send_error(404, "Not Found")

    def handle_api_request(self, parsed_path, is_post=False):
        """Handle mock API responses"""

        if parsed_path.path == '/api/test/start':
            if is_post:
                # Generate a test ID
                test_id = f"test_{int(time.time())}_{random.randint(1000, 9999)}"
                response = f"testId={test_id}&status=RUNNING"

                self.send_response(200)
                self.send_header('Content-type', 'application/x-www-form-urlencoded')
                self.end_headers()
                self.wfile.write(response.encode())

                print(f"✅ Started test: {test_id}")
            else:
                self.send_error(405, "Method Not Allowed")

        elif parsed_path.path.startswith('/api/test/progress/'):
            test_id = parsed_path.path.split('/')[-1]

            # Simulate progress
            progress = {
                'testId': test_id,
                'status': 'RUNNING',
                'percentage': str(min(95, random.randint(5, 95))),
                'currentRecords': str(random.randint(1000, 10000)),
                'totalRecords': '10000',
                'recordsPerSecond': str(random.randint(800, 1200)),
                'elapsedTime': str(random.randint(1, 15)),
                'availablePages': str(random.randint(1, 5)),
                'totalPages': '10'
            }

            response = '&'.join([f"{k}={v}" for k, v in progress.items()])

            self.send_response(200)
            self.send_header('Content-type', 'application/x-www-form-urlencoded')
            self.end_headers()
            self.wfile.write(response.encode())

        elif parsed_path.path.startswith('/api/test/results/'):
            test_id = parsed_path.path.split('/')[-1]

            # Simulate test results
            metrics = {
                'testId': test_id,
                'fillTime': '2500',
                'firstPageRenderTime': '180',
                'fullRenderTime': '3200',
                'totalPages': '10',
                'peakMemoryMB': '128',
                'throughput': '4000'
            }

            response = '&'.join([f"{k}={v}" for k, v in metrics.items()])

            self.send_response(200)
            self.send_header('Content-type', 'application/x-www-form-urlencoded')
            self.end_headers()
            self.wfile.write(response.encode())

            print(f"✅ Generated results for test: {test_id}")

        else:
            self.send_error(404, "API endpoint not found")

def run_mock_server():
    PORT = 8083

    with socketserver.TCPServer(("", PORT), MockPerformanceHandler) as httpd:
        print(f"🚀 Mock Performance Server running at http://localhost:{PORT}")
        print(f"📊 Access the performance testing interface: http://localhost:{PORT}/index.html")
        print("🔧 This is a demonstration server showing the UI and performance metrics")
        print("⚠️  Note: This is a simulation - actual JasperReports processing is not performed")
        print()

        try:
            httpd.serve_forever()
        except KeyboardInterrupt:
            print("\n⏹️  Server stopped by user")

if __name__ == "__main__":
    run_mock_server()