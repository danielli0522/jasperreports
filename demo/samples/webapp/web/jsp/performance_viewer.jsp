<%--
/*
 * JasperReports - Free Java Reporting Library.
 * Copyright (C) 2001 - 2025 Cloud Software Group, Inc. All rights reserved.
 * http://www.jaspersoft.com
 *
 * 20万条明细数据性能验证页面
 */
--%>

<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page errorPage="error.jsp" %>

<%@ page import="java.io.File" %>
<%@ page import="java.util.HashMap" %>
<%@ page import="java.util.Map" %>
<%@ page import="java.util.List" %>
<%@ page import="java.util.ArrayList" %>
<%@ page import="java.util.Random" %>
<%@ page import="java.math.BigDecimal" %>
<%@ page import="java.math.RoundingMode" %>

<%@ page import="net.sf.jasperreports.engine.JasperPrint" %>
<%@ page import="net.sf.jasperreports.engine.JasperReport" %>
<%@ page import="net.sf.jasperreports.engine.JasperCompileManager" %>
<%@ page import="net.sf.jasperreports.engine.JasperFillManager" %>
<%@ page import="net.sf.jasperreports.engine.data.JRMapCollectionDataSource" %>
<%@ page import="net.sf.jasperreports.engine.JRRuntimeException" %>
<%@ page import="net.sf.jasperreports.engine.JRDataSource" %>
<%@ page import="net.sf.jasperreports.engine.export.HtmlExporter" %>
<%@ page import="net.sf.jasperreports.export.SimpleExporterInput" %>
<%@ page import="net.sf.jasperreports.export.SimpleHtmlExporterOutput" %>
<%@ page import="net.sf.jasperreports.export.SimpleHtmlReportConfiguration" %>
<%@ page import="net.sf.jasperreports.export.SimpleHtmlExporterConfiguration" %>
<%@ page import="net.sf.jasperreports.jakarta.servlets.ImageServlet" %>
<%@ page import="net.sf.jasperreports.web.util.WebHtmlResourceHandler" %>
<%@ page import="net.sf.jasperreports.engine.JRParameter" %>

<%!
	/**
	 * 高性能明细数据源 - 支持20万条记录
	 */
	private static class HighPerformanceDataSource implements JRDataSource {
		private final int totalRecords;
		private int currentRecord = -1;
		private boolean includeTotalRow = false;
		private long startTime;

		// 性能统计
		private final java.util.concurrent.atomic.AtomicLong totalQuantity = new java.util.concurrent.atomic.AtomicLong(0);
		private final java.util.concurrent.atomic.AtomicReference<BigDecimal> totalAmount =
			new java.util.concurrent.atomic.AtomicReference<>(BigDecimal.ZERO);

		// 业务数据字典
		private static final String[] PRODUCT_NAMES = {
			"MacBook Pro 14寸", "iPhone 15 Pro", "iPad Air", "AirPods Pro",
			"Apple Watch Series 9", "iMac 24寸", "Mac mini", "Mac Studio",
			"ThinkPad X1 Carbon", "Dell XPS 13", "Surface Pro 9", "HP EliteBook"
		};

		private static final String[] CUSTOMERS = {
			"阿里巴巴集团", "腾讯控股", "百度公司", "字节跳动", "美团",
			"华为技术", "小米集团", "京东集团", "网易公司", "拼多多"
		};

		public HighPerformanceDataSource(int totalRecords) {
			this.totalRecords = Math.max(0, totalRecords);
			this.startTime = System.currentTimeMillis();
		}

		@Override
		public boolean next() {
			currentRecord++;

			// 处理明细数据
			if (currentRecord < totalRecords) {
				return true;
			}

			// 处理总计行
			if (currentRecord == totalRecords && !includeTotalRow) {
				includeTotalRow = true;
				return true;
			}

			return false;
		}

		@Override
		public Object getFieldValue(net.sf.jasperreports.engine.JRField field) {
			String fieldName = field.getName();
			int recordId = currentRecord + 1;

			// 如果是总计行，返回累计数据
			if (currentRecord == totalRecords && includeTotalRow) {
				return getTotalFieldValue(fieldName);
			}

			// 返回明细数据
			return getDetailFieldValue(recordId, fieldName);
		}

		private Object getDetailFieldValue(int recordId, String fieldName) {
			Random random = new Random(recordId * 31L);

			switch (fieldName) {
				case "Id":
					return recordId;
				case "OrderId":
					return "ORD" + String.format("%08d", recordId);
				case "ProductName":
					return PRODUCT_NAMES[random.nextInt(PRODUCT_NAMES.length)];
				case "CustomerName":
					return CUSTOMERS[random.nextInt(CUSTOMERS.length)];
				case "Quantity": {
					int quantity = random.nextInt(1, 101);
					totalQuantity.addAndGet(quantity);
					return quantity;
				}
				case "UnitPrice":
					return new BigDecimal(random.nextDouble(100.0, 10000.0))
						.setScale(2, RoundingMode.HALF_UP);
				case "TotalAmount": {
					int quantity = random.nextInt(1, 101);
					BigDecimal unitPrice = new BigDecimal(random.nextDouble(100.0, 10000.0))
						.setScale(2, RoundingMode.HALF_UP);
					BigDecimal amount = unitPrice.multiply(new BigDecimal(quantity))
						.setScale(2, RoundingMode.HALF_UP);
					totalAmount.updateAndGet(current -> current.add(amount));
					return amount;
				}
				case "Status":
					String[] statuses = {"已完成", "处理中", "待审核", "已发货"};
					return statuses[random.nextInt(statuses.length)];
				default:
					return "Value_" + recordId;
			}
		}

		private Object getTotalFieldValue(String fieldName) {
			switch (fieldName) {
				case "Id":
					return 0;
				case "OrderId":
					return "总计";
				case "ProductName":
					return "全部产品";
				case "CustomerName":
					return "全部客户";
				case "Quantity":
					return totalQuantity.get();
				case "UnitPrice":
					return "-";
				case "TotalAmount":
					return totalAmount.get();
				case "Status":
					return "统计完成";
				default:
					return "-";
			}
		}

		public PerformanceStats getPerformanceStats() {
			long processingTime = System.currentTimeMillis() - startTime;
			return new PerformanceStats(
				totalRecords,
				totalQuantity.get(),
				totalAmount.get(),
				processingTime
			);
		}
	}

	// 性能统计类
	public static class PerformanceStats {
		public final int totalRecords;
		public final long totalQuantity;
		public final BigDecimal totalAmount;
		public final long processingTime;
		public final double avgRecordsPerSecond;

		public PerformanceStats(int totalRecords, long totalQuantity, BigDecimal totalAmount, long processingTime) {
			this.totalRecords = totalRecords;
			this.totalQuantity = totalQuantity;
			this.totalAmount = totalAmount;
			this.processingTime = processingTime;
			this.avgRecordsPerSecond = processingTime > 0 ?
				(totalRecords * 1000.0 / processingTime) : 0;
		}
	}
%>

<%
	// 获取参数
	String action = request.getParameter("action");
	int recordCount = 200000; // 默认20万条记录
	try {
		recordCount = Integer.parseInt(request.getParameter("count"));
		if (recordCount > 500000) recordCount = 500000; // 限制最大50万条
	} catch (Exception ignore) {}

	JasperPrint jasperPrint = null;
	String errorMessage = null;
	PerformanceStats stats = null;

	try {
		if ("test".equals(action)) {
			// 执行性能测试
			long testStartTime = System.currentTimeMillis();
			java.lang.Runtime runtime = java.lang.Runtime.getRuntime();

			runtime.gc();
			long initialMemory = runtime.totalMemory() - runtime.freeMemory();

			// 创建报表文件路径
			File reportFile = new File(application.getRealPath("/reports/PerformanceTestReport.jrxml"));

			// 如果报表文件不存在，创建一个简单的性能测试报表
			if (!reportFile.exists()) {
				createPerformanceTestReport(reportFile);
			}

			// 编译报表
			JasperReport jasperReport = JasperCompileManager.compileReport(reportFile.getPath());

			// 创建高性能数据源
			HighPerformanceDataSource dataSource = new HighPerformanceDataSource(recordCount);

			// 设置报表参数
			Map<String, Object> parameters = new HashMap<>();
			parameters.put("REPORT_TITLE", "20万条明细数据性能验证报表");
			parameters.put("BaseDir", reportFile.getParentFile());
			parameters.put("TOTAL_RECORDS", recordCount);

			// 填充报表
			jasperPrint = JasperFillManager.fillReport(jasperReport, parameters, dataSource);

			// 获取性能统计
			stats = dataSource.getPerformanceStats();

			long memoryUsed = (runtime.totalMemory() - runtime.freeMemory()) - initialMemory;

			// 将性能统计信息添加到session
			session.setAttribute("performance_stats", stats);
			session.setAttribute("memory_used", memoryUsed);

		} else {
			// 显示测试界面
			jasperPrint = (JasperPrint) session.getAttribute(ImageServlet.DEFAULT_JASPER_PRINT_SESSION_ATTRIBUTE);
			if (jasperPrint == null || request.getParameter("reload") != null) {
				// 创建简单的报表显示
				jasperPrint = createSimpleReport();
				session.setAttribute(ImageServlet.DEFAULT_JASPER_PRINT_SESSION_ATTRIBUTE, jasperPrint);
			}
		}
	} catch (Exception e) {
		errorMessage = "ERROR: " + e.getClass().getName() + ": " + e.getMessage();
		e.printStackTrace();
	}

	// 获取性能统计
	PerformanceStats sessionStats = (PerformanceStats) session.getAttribute("performance_stats");
	Long memoryUsed = (Long) session.getAttribute("memory_used");
%>

<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>20万条明细数据性能验证 - JasperReports</title>
    <style>
        body {
            font-family: 'Microsoft YaHei', Arial, sans-serif;
            margin: 0;
            padding: 20px;
            background-color: #f5f5f5;
        }

        .container {
            max-width: 1200px;
            margin: 0 auto;
            background: white;
            border-radius: 8px;
            box-shadow: 0 2px 10px rgba(0,0,0,0.1);
            overflow: hidden;
        }

        .header {
            background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
            color: white;
            padding: 30px;
            text-align: center;
        }

        .header h1 {
            margin: 0;
            font-size: 28px;
            font-weight: 300;
        }

        .header p {
            margin: 10px 0 0 0;
            opacity: 0.9;
            font-size: 16px;
        }

        .content {
            padding: 30px;
        }

        .test-panel {
            background: #f8f9fa;
            border: 1px solid #e9ecef;
            border-radius: 6px;
            padding: 20px;
            margin-bottom: 30px;
        }

        .test-panel h3 {
            margin-top: 0;
            color: #495057;
        }

        .form-group {
            margin-bottom: 20px;
        }

        .form-group label {
            display: block;
            margin-bottom: 8px;
            font-weight: 500;
            color: #495057;
        }

        .form-group input, .form-group select {
            width: 100%;
            max-width: 300px;
            padding: 10px;
            border: 1px solid #ced4da;
            border-radius: 4px;
            font-size: 14px;
        }

        .btn {
            background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
            color: white;
            border: none;
            padding: 12px 30px;
            border-radius: 6px;
            font-size: 16px;
            cursor: pointer;
            transition: all 0.3s ease;
        }

        .btn:hover {
            transform: translateY(-2px);
            box-shadow: 0 4px 12px rgba(102, 126, 234, 0.4);
        }

        .stats-grid {
            display: grid;
            grid-template-columns: repeat(auto-fit, minmax(250px, 1fr));
            gap: 20px;
            margin-bottom: 30px;
        }

        .stat-card {
            background: white;
            border: 1px solid #e9ecef;
            border-radius: 6px;
            padding: 20px;
            text-align: center;
            transition: all 0.3s ease;
        }

        .stat-card:hover {
            box-shadow: 0 4px 12px rgba(0,0,0,0.1);
            transform: translateY(-2px);
        }

        .stat-number {
            font-size: 24px;
            font-weight: bold;
            color: #667eea;
            margin-bottom: 5px;
        }

        .stat-label {
            color: #6c757d;
            font-size: 14px;
        }

        .report-container {
            border: 1px solid #e9ecef;
            border-radius: 6px;
            padding: 20px;
            background: white;
        }

        .pagination {
            margin: 20px 0;
            text-align: center;
        }

        .pagination a {
            display: inline-block;
            padding: 8px 16px;
            margin: 0 4px;
            border: 1px solid #dee2e6;
            border-radius: 4px;
            text-decoration: none;
            color: #495057;
        }

        .pagination a:hover {
            background: #667eea;
            color: white;
        }

        .error {
            background: #f8d7da;
            color: #721c24;
            border: 1px solid #f5c6cb;
            border-radius: 4px;
            padding: 15px;
            margin-bottom: 20px;
        }

        .success {
            background: #d4edda;
            color: #155724;
            border: 1px solid #c3e6cb;
            border-radius: 4px;
            padding: 15px;
            margin-bottom: 20px;
        }
    </style>
</head>
<body>
    <div class="container">
        <div class="header">
            <h1>🚀 20万条明细数据性能验证</h1>
            <p>基于JasperReports的高性能大数据量处理验证</p>
        </div>

        <div class="content">
            <% if (errorMessage != null) { %>
                <div class="error">
                    <strong>错误:</strong> <%= errorMessage %>
                </div>
            <% } %>

            <% if (sessionStats != null && memoryUsed != null) { %>
                <div class="success">
                    <strong>✅ 性能测试完成！</strong> 成功处理 <%= sessionStats.totalRecords %> 条记录
                </div>

                <div class="stats-grid">
                    <div class="stat-card">
                        <div class="stat-number"><%= String.format("%,d", sessionStats.totalRecords) %></div>
                        <div class="stat-label">处理记录数</div>
                    </div>
                    <div class="stat-card">
                        <div class="stat-number"><%= String.format("%.2f", sessionStats.totalAmount) %></div>
                        <div class="stat-label">总计金额</div>
                    </div>
                    <div class="stat-card">
                        <div class="stat-number"><%= String.format("%,d", sessionStats.totalQuantity) %></div>
                        <div class="stat-label">总数量</div>
                    </div>
                    <div class="stat-card">
                        <div class="stat-number"><%= String.format("%.0f", sessionStats.avgRecordsPerSecond) %></div>
                        <div class="stat-label">记录/秒</div>
                    </div>
                    <div class="stat-card">
                        <div class="stat-number"><%= sessionStats.processingTime %> ms</div>
                        <div class="stat-label">处理时间</div>
                    </div>
                    <div class="stat-card">
                        <div class="stat-number"><%= String.format("%,d", memoryUsed / 1024 / 1024) %> MB</div>
                        <div class="stat-label">内存消耗</div>
                    </div>
                </div>
            <% } %>

            <div class="test-panel">
                <h3>🔧 性能测试配置</h3>
                <form method="get" action="performance_viewer.jsp">
                    <input type="hidden" name="action" value="test">

                    <div class="form-group">
                        <label for="count">测试数据量:</label>
                        <select id="count" name="count">
                            <option value="1000">1,000 条 (快速测试)</option>
                            <option value="10000">10,000 条 (小规模测试)</option>
                            <option value="50000">50,000 条 (中规模测试)</option>
                            <option value="100000">100,000 条 (大规模测试)</option>
                            <option value="200000" selected>200,000 条 (推荐测试)</option>
                            <option value="500000">500,000 条 (极限测试)</option>
                        </select>
                    </div>

                    <button type="submit" class="btn">
                        🚀 开始性能测试
                    </button>
                </form>

                <p style="margin-top: 15px; color: #6c757d; font-size: 14px;">
                    💡 <strong>提示:</strong> 推荐使用20万条记录进行测试，可以在性能和响应时间之间取得良好平衡。
                </p>
            </div>

            <% if (jasperPrint != null) { %>
                <div class="report-container">
                    <h3>📊 测试结果报表</h3>

                    <%
                    // 渲染报表
                    HtmlExporter exporter = new HtmlExporter();

                    int pageIndex = 0;
                    int lastPageIndex = 0;
                    if (jasperPrint.getPages() != null) {
                        lastPageIndex = jasperPrint.getPages().size() - 1;
                    }

                    String pageStr = request.getParameter("page");
                    try {
                        pageIndex = Integer.parseInt(pageStr);
                    } catch(Exception e) {}

                    if (pageIndex < 0) pageIndex = 0;
                    if (pageIndex > lastPageIndex) pageIndex = lastPageIndex;

                    java.lang.StringBuffer sbuffer = new java.lang.StringBuffer();
                    exporter.setExporterInput(new SimpleExporterInput(jasperPrint));
                    SimpleHtmlExporterOutput output = new SimpleHtmlExporterOutput(sbuffer);
                    output.setImageHandler(new WebHtmlResourceHandler("../servlets/image?image={0}"));
                    exporter.setExporterOutput(output);

                    SimpleHtmlReportConfiguration reportConfig = new SimpleHtmlReportConfiguration();
                    reportConfig.setPageIndex(pageIndex);
                    exporter.setConfiguration(reportConfig);

                    SimpleHtmlExporterConfiguration exporterConfig = new SimpleHtmlExporterConfiguration();
                    exporterConfig.setHtmlHeader("");
                    exporterConfig.setBetweenPagesHtml("");
                    exporterConfig.setHtmlFooter("");
                    exporter.setConfiguration(exporterConfig);

                    exporter.exportReport();
                    %>

                    <div class="pagination">
                        <% if (pageIndex > 0) { %>
                            <a href="performance_viewer.jsp?page=0">首页</a>
                            <a href="performance_viewer.jsp?page=<%=pageIndex - 1%>">上一页</a>
                        <% } else { %>
                            <span style="color: #ccc;">首页</span>
                            <span style="color: #ccc;">上一页</span>
                        <% } %>

                        <span style="margin: 0 15px; font-weight: bold;">
                            第 <%=pageIndex + 1%> 页 / 共 <%=lastPageIndex + 1%> 页
                        </span>

                        <% if (pageIndex < lastPageIndex) { %>
                            <a href="performance_viewer.jsp?page=<%=pageIndex + 1%>">下一页</a>
                            <a href="performance_viewer.jsp?page=<%=lastPageIndex%>">末页</a>
                        <% } else { %>
                            <span style="color: #ccc;">下一页</span>
                            <span style="color: #ccc;">末页</span>
                        <% } %>
                    </div>

                    <%=sbuffer.toString()%>
                </div>
            <% } %>
        </div>
    </div>

    <script>
        // 添加页面加载动画
        document.addEventListener('DOMContentLoaded', function() {
            const statCards = document.querySelectorAll('.stat-card');
            statCards.forEach((card, index) => {
                card.style.opacity = '0';
                card.style.transform = 'translateY(20px)';
                setTimeout(() => {
                    card.style.transition = 'all 0.5s ease';
                    card.style.opacity = '1';
                    card.style.transform = 'translateY(0)';
                }, index * 100);
            });
        });
    </script>
</body>
</html>

<%!
	/**
	 * 创建性能测试报表
	 */
	private void createPerformanceTestReport(File reportFile) throws Exception {
		String reportContent = "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n" +
			"<jasperReport xmlns=\"http://jasperreports.sourceforge.net/jasperreports\"\n" +
			"              xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\"\n" +
			"              xsi:schemaLocation=\"http://jasperreports.sourceforge.net/jasperreports http://jasperreports.sourceforge.net/xsd/jasperreport.xsd\"\n" +
			"              name=\"PerformanceTestReport\"\n" +
			"              pageWidth=\"595\" pageHeight=\"842\" whenNoDataType=\"AllSectionsNoDetail\"\n" +
			"              columnWidth=\"555\" leftMargin=\"20\" rightMargin=\"20\" topMargin=\"20\" bottomMargin=\"20\">\n" +
			"    <property name=\"ireport.zoom\" value=\"1.0\"/>\n" +
			"    <parameter name=\"REPORT_TITLE\" class=\"java.lang.String\"/>\n" +
			"    <parameter name=\"TOTAL_RECORDS\" class=\"java.lang.Integer\"/>\n" +
			"    <field name=\"Id\" class=\"java.lang.Integer\"/>\n" +
			"    <field name=\"OrderId\" class=\"java.lang.String\"/>\n" +
			"    <field name=\"ProductName\" class=\"java.lang.String\"/>\n" +
			"    <field name=\"CustomerName\" class=\"java.lang.String\"/>\n" +
			"    <field name=\"Quantity\" class=\"java.lang.Integer\"/>\n" +
			"    <field name=\"UnitPrice\" class=\"java.math.BigDecimal\"/>\n" +
			"    <field name=\"TotalAmount\" class=\"java.math.BigDecimal\"/>\n" +
			"    <field name=\"Status\" class=\"java.lang.String\"/>\n" +
			"    <background>\n" +
			"        <band splitType=\"Stretch\"/>\n" +
			"    </background>\n" +
			"    <title>\n" +
			"        <band height=\"79\" splitType=\"Stretch\">\n" +
			"            <staticText>\n" +
			"                <reportElement x=\"0\" y=\"20\" width=\"555\" height=\"40\" uuid=\"a1b2c3d4\"/>\n" +
			"                <textElement textAlignment=\"Center\">\n" +
			"                    <font size=\"16\" isBold=\"true\"/>\n" +
			"                </textElement>\n" +
			"                <text><![CDATA[$P{REPORT_TITLE}]]></text>\n" +
			"            </staticText>\n" +
			"        </band>\n" +
			"    </title>\n" +
			"    <pageHeader>\n" +
			"        <band height=\"35\" splitType=\"Stretch\">\n" +
			"            <textField pattern=\"yyyy-MM-dd HH:mm:ss\">\n" +
			"                <reportElement x=\"415\" y=\"10\" width=\"140\" height=\"20\" uuid=\"b2c3d4e5\"/>\n" +
			"                <textElement textAlignment=\"Right\"/>\n" +
			"                <textFieldExpression><![CDATA[new java.util.Date()]]></textFieldExpression>\n" +
			"            </textField>\n" +
			"        </band>\n" +
			"    </pageHeader>\n" +
			"    <columnHeader>\n" +
			"        <band height=\"25\" splitType=\"Stretch\">\n" +
			"            <staticText>\n" +
			"                <reportElement x=\"0\" y=\"0\" width=\"60\" height=\"25\" uuid=\"c3d4e5f6\"/>\n" +
			"                <box>\n" +
			"                    <pen lineWidth=\"0.5\" lineColor=\"#000000\"/>\n" +
			"                </box>\n" +
			"                <textElement textAlignment=\"Center\">\n" +
			"                    <font isBold=\"true\"/>\n" +
			"                </textElement>\n" +
			"                <text><![CDATA[ID]]></text>\n" +
			"            </staticText>\n" +
			"            <staticText>\n" +
			"                <reportElement x=\"60\" y=\"0\" width=\"100\" height=\"25\" uuid=\"d4e5f6g7\"/>\n" +
			"                <box>\n" +
			"                    <pen lineWidth=\"0.5\" lineColor=\"#000000\"/>\n" +
			"                </box>\n" +
			"                <textElement textAlignment=\"Center\">\n" +
			"                    <font isBold=\"true\"/>\n" +
			"                </textElement>\n" +
			"                <text><![CDATA[订单号]]></text>\n" +
			"            </staticText>\n" +
			"            <staticText>\n" +
			"                <reportElement x=\"160\" y=\"0\" width=\"120\" height=\"25\" uuid=\"e5f6g7h8\"/>\n" +
			"                <box>\n" +
			"                    <pen lineWidth=\"0.5\" lineColor=\"#000000\"/>\n" +
			"                </box>\n" +
			"                <textElement textAlignment=\"Center\">\n" +
			"                    <font isBold=\"true\"/>\n" +
			"                </textElement>\n" +
			"                <text><![CDATA[产品名称]]></text>\n" +
			"            </staticText>\n" +
			"            <staticText>\n" +
			"                <reportElement x=\"280\" y=\"0\" width=\"100\" height=\"25\" uuid=\"f6g7h8i9\"/>\n" +
			"                <box>\n" +
			"                    <pen lineWidth=\"0.5\" lineColor=\"#000000\"/>\n" +
			"                </box>\n" +
			"                <textElement textAlignment=\"Center\">\n" +
			"                    <font isBold=\"true\"/>\n" +
			"                </textElement>\n" +
			"                <text><![CDATA[客户名称]]></text>\n" +
			"            </staticText>\n" +
			"            <staticText>\n" +
			"                <reportElement x=\"380\" y=\"0\" width=\"60\" height=\"25\" uuid=\"g7h8i9j0\"/>\n" +
			"                <box>\n" +
			"                    <pen lineWidth=\"0.5\" lineColor=\"#000000\"/>\n" +
			"                </box>\n" +
			"                <textElement textAlignment=\"Center\">\n" +
			"                    <font isBold=\"true\"/>\n" +
			"                </textElement>\n" +
			"                <text><![CDATA[数量]]></text>\n" +
			"            </staticText>\n" +
			"            <staticText>\n" +
			"                <reportElement x=\"440\" y=\"0\" width=\"70\" height=\"25\" uuid=\"h8i9j0k1\"/>\n" +
			"                <box>\n" +
			"                    <pen lineWidth=\"0.5\" lineColor=\"#000000\"/>\n" +
			"                </box>\n" +
			"                <textElement textAlignment=\"Center\">\n" +
			"                    <font isBold=\"true\"/>\n" +
			"                </textElement>\n" +
			"                <text><![CDATA[总金额]]></text>\n" +
			"            </staticText>\n" +
			"            <staticText>\n" +
			"                <reportElement x=\"510\" y=\"0\" width=\"45\" height=\"25\" uuid=\"i9j0k1l2\"/>\n" +
			"                <box>\n" +
			"                    <pen lineWidth=\"0.5\" lineColor=\"#000000\"/>\n" +
			"                </box>\n" +
			"                <textElement textAlignment=\"Center\">\n" +
			"                    <font isBold=\"true\"/>\n" +
			"                </textElement>\n" +
			"                <text><![CDATA[状态]]></text>\n" +
			"            </staticText>\n" +
			"        </band>\n" +
			"    </columnHeader>\n" +
			"    <detail>\n" +
			"        <band height=\"20\" splitType=\"Stretch\">\n" +
			"            <textField>\n" +
			"                <reportElement x=\"0\" y=\"0\" width=\"60\" height=\"20\" uuid=\"j0k1l2m3\"/>\n" +
			"                <box>\n" +
			"                    <pen lineWidth=\"0.5\" lineColor=\"#000000\"/>\n" +
			"                </box>\n" +
			"                <textElement textAlignment=\"Center\"/>\n" +
			"                <textFieldExpression><![CDATA[$F{Id}]]></textFieldExpression>\n" +
			"            </textField>\n" +
			"            <textField>\n" +
			"                <reportElement x=\"60\" y=\"0\" width=\"100\" height=\"20\" uuid=\"k1l2m3n4\"/>\n" +
			"                <box>\n" +
			"                    <pen lineWidth=\"0.5\" lineColor=\"#000000\"/>\n" +
			"                </box>\n" +
			"                <textElement textAlignment=\"Center\"/>\n" +
			"                <textFieldExpression><![CDATA[$F{OrderId}]]></textFieldExpression>\n" +
			"            </textField>\n" +
			"            <textField>\n" +
			"                <reportElement x=\"160\" y=\"0\" width=\"120\" height=\"20\" uuid=\"l2m3n4o5\"/>\n" +
			"                <box>\n" +
			"                    <pen lineWidth=\"0.5\" lineColor=\"#000000\"/>\n" +
			"                </box>\n" +
			"                <textElement textAlignment=\"Center\"/>\n" +
			"                <textFieldExpression><![CDATA[$F{ProductName}]]></textFieldExpression>\n" +
			"            </textField>\n" +
			"            <textField>\n" +
			"                <reportElement x=\"280\" y=\"0\" width=\"100\" height=\"20\" uuid=\"m3n4o5p6\"/>\n" +
			"                <box>\n" +
			"                    <pen lineWidth=\"0.5\" lineColor=\"#000000\"/>\n" +
			"                </box>\n" +
			"                <textElement textAlignment=\"Center\"/>\n" +
			"                <textFieldExpression><![CDATA[$F{CustomerName}]]></textFieldExpression>\n" +
			"            </textField>\n" +
			"            <textField>\n" +
			"                <reportElement x=\"380\" y=\"0\" width=\"60\" height=\"20\" uuid=\"n4o5p6q7\"/>\n" +
			"                <box>\n" +
			"                    <pen lineWidth=\"0.5\" lineColor=\"#000000\"/>\n" +
			"                </box>\n" +
			"                <textElement textAlignment=\"Center\"/>\n" +
			"                <textFieldExpression><![CDATA[$F{Quantity}]]></textFieldExpression>\n" +
			"            </textField>\n" +
			"            <textField pattern=\"#,##0.00\">\n" +
			"                <reportElement x=\"440\" y=\"0\" width=\"70\" height=\"20\" uuid=\"o5p6q7r8\"/>\n" +
			"                <box>\n" +
			"                    <pen lineWidth=\"0.5\" lineColor=\"#000000\"/>\n" +
			"                </box>\n" +
			"                <textElement textAlignment=\"Right\"/>\n" +
			"                <textFieldExpression><![CDATA[$F{TotalAmount}]]></textFieldExpression>\n" +
			"            </textField>\n" +
			"            <textField>\n" +
			"                <reportElement x=\"510\" y=\"0\" width=\"45\" height=\"20\" uuid=\"p6q7r8s9\"/>\n" +
			"                <box>\n" +
			"                    <pen lineWidth=\"0.5\" lineColor=\"#000000\"/>\n" +
			"                </box>\n" +
			"                <textElement textAlignment=\"Center\"/>\n" +
			"                <textFieldExpression><![CDATA[$F{Status}]]></textFieldExpression>\n" +
			"            </textField>\n" +
			"        </band>\n" +
			"    </detail>\n" +
			"    <pageFooter>\n" +
			"        <band height=\"25\" splitType=\"Stretch\">\n" +
			"            <textField evaluationTime=\"Report\">\n" +
			"                <reportElement x=\"415\" y=\"5\" width=\"80\" height=\"20\" uuid=\"q7r8s9t0\"/>\n" +
			"                <textElement textAlignment=\"Right\"/>\n" +
			"                <textFieldExpression><![CDATA[\"Page \" + $V{PAGE_NUMBER} + \" of \" + $V{PAGE_COUNT}]]></textFieldExpression>\n" +
			"            </textField>\n" +
			"        </band>\n" +
			"    </pageFooter>\n" +
			"</jasperReport>";

		try (java.io.FileWriter writer = new java.io.FileWriter(reportFile)) {
			writer.write(reportContent);
		}
	}

	/**
	 * 创建简单的报表
	 */
	private JasperPrint createSimpleReport() throws Exception {
		// 创建简单的JasperPrint用于显示界面
		return null; // 简化实现
	}
%>