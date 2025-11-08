<%--
/*
 * JasperReports - Free Java Reporting Library.
 * Copyright (C) 2001 - 2025 Cloud Software Group, Inc. All rights reserved.
 * http://www.jaspersoft.com
 *
 * Unless you have purchased a commercial license agreement from Jaspersoft,
 * the following license terms apply:
 *
 * This program is part of JasperReports.
 *
 * JasperReports is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Lesser General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * JasperReports is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public License
 * along with JasperReports. If not, see <http://www.gnu.org/licenses/>.
 */
--%>

<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page errorPage="error.jsp" %>

<%@ page import="java.io.File" %>
<%@ page import="java.util.HashMap" %>
<%@ page import="java.util.Map" %>
<%@ page import="java.util.List" %>

<%@ page import="datasource.WebappDataSource" %>
<%@ page import="datasource.ShipmentsDataFactory" %>
<%@ page import="datasource.DetailSubjectDataSource" %>
<%@ page import="net.sf.jasperreports.engine.data.JRMapCollectionDataSource" %>
<%@ page import="net.sf.jasperreports.engine.JRRuntimeException" %>
<%@ page import="net.sf.jasperreports.engine.JasperFillManager" %>
<%@ page import="net.sf.jasperreports.engine.JasperPrint" %>
<%@ page import="net.sf.jasperreports.engine.JasperReport" %>
<%@ page import="net.sf.jasperreports.engine.JasperCompileManager" %>
<%@ page import="net.sf.jasperreports.engine.JRDataSource" %>
<%@ page import="net.sf.jasperreports.engine.export.HtmlExporter" %>
<%@ page import="net.sf.jasperreports.engine.util.JRLoader" %>
<%@ page import="net.sf.jasperreports.export.SimpleExporterInput" %>
<%@ page import="net.sf.jasperreports.export.SimpleHtmlExporterOutput" %>
<%@ page import="net.sf.jasperreports.export.SimpleHtmlExporterConfiguration" %>
<%@ page import="net.sf.jasperreports.export.SimpleHtmlReportConfiguration" %>
<%@ page import="net.sf.jasperreports.jakarta.servlets.ImageServlet" %>
<%@ page import="net.sf.jasperreports.web.util.WebHtmlResourceHandler" %>
<%@ page import="net.sf.jasperreports.engine.JRParameter" %>

<%!
	/**
	 * 创建明细科目模拟数据
	 */
	private java.util.List<java.util.Map<String, ?>> createSubjectData(int count) {
		java.util.List<java.util.Map<String, ?>> result = new java.util.ArrayList<>();

		String[] subjectNames = {
			"土地成本", "前期工程费", "建安工程费", "基础设施费", "配套设施费",
			"开发间接费", "营销费用", "管理费用", "财务费用", "税金",
			"其他费用", "不可预见费", "设计费", "监理费", "勘察费"
		};

		String[] categoryNames = {
			"成本类科目", "费用类科目", "资产类科目", "损益类科目"
		};

		String[] majorCategories = {
			"开发成本", "期间费用", "固定资产", "无形资产"
		};

		java.util.Random random = new java.util.Random();

		for (int i = 0; i < count; i++) {
			java.util.Map<String, Object> record = new java.util.HashMap<>();

			// 基础字段
			record.put("科目名称", subjectNames[i % subjectNames.length] + (i >= subjectNames.length ? "_" + (i / subjectNames.length + 1) : ""));
			record.put("科目类别名称", categoryNames[i % categoryNames.length]);
			record.put("科目说明", "科目编号" + String.format("%03d", i + 1) + "的详细说明");
			record.put("科目短编码", "SUB" + String.format("%03d", i + 1));
			record.put("科目编码", "SUBJECT." + String.format("%04d", i + 1001));

			// 层级信息
			record.put("层级编码", String.valueOf(i / 10 + 1) + "." + String.valueOf(i % 10 + 1));
			record.put("父级节点", i >= 10 ? "SUBJECT." + String.format("%04d", 1000 + i / 10) : null);
			record.put("科目级数", i >= 10 ? 2 : 1);
			record.put("是否为末级科目", i < 40 ? "是" : "否");

			// 管控分类
			record.put("集团管控科目", i < 20 ? "是" : "否");
			record.put("成本管控科目", i % 3 == 0 ? "是" : "否");
			record.put("按业态管理", i % 2 == 0 ? "是" : "否");
			record.put("是否启用", i < 45 ? "是" : "否");

			// 大类信息
			record.put("科目大类", majorCategories[i % majorCategories.length]);
			record.put("科目类别枚举", String.valueOf(i % 4 + 1));

			// 分摊模式
			record.put("分摊模式", i % 3 == 0 ? "按面积分摊" : i % 3 == 1 ? "按户数分摊" : "按价值分摊");
			record.put("分摊模式枚举", String.valueOf(i % 3 + 1));

			// 基础值
			record.put("测算基础值", Math.round(random.nextDouble() * 100000 * 100) / 100.0);
			record.put("测算基础", i % 2 == 0 ? "建筑面积" : "土地面积");
			record.put("测算单位", i % 2 == 0 ? "平方米" : "亩");

			// GUID字段 (模拟数据库中的实际ID)
			record.put("项目分期GUID", generateGUID(1, i + 1));
			record.put("所属标准科目GUID", generateGUID(2, i + 1));
			record.put("所属科目模板库GUID", generateGUID(3, i + 1));
			record.put("项目科目id", "PROJ_" + String.format("%06d", i + 1));
			record.put("主键", "PK_" + String.format("%08d", i + 1));

			// 时间戳
			java.util.Calendar cal = java.util.Calendar.getInstance();
			cal.add(java.util.Calendar.DAY_OF_MONTH, -random.nextInt(30));
			record.put("ETL更新时间", new java.sql.Timestamp(cal.getTimeInMillis()));
			cal.add(java.util.Calendar.HOUR, -random.nextInt(24));
			record.put("时间戳", new java.sql.Timestamp(cal.getTimeInMillis()));

			result.add(record);
		}

		return result;
	}

	/**
	 * 生成模拟的GUID
	 */
	private String generateGUID(int prefix, int suffix) {
		return String.format("3a1c1f89-84%02x-6d1b-b728-%08x", prefix, suffix * 10000000L + suffix);
	}
%>

<%
	// 保留查询参数用于分页链接
	String reportParam = request.getParameter("report");
	String sizeParam = request.getParameter("size");
	String startYearParam = request.getParameter("startYear");
	String endYearParam = request.getParameter("endYear");

	// 构建查询字符串
	StringBuilder queryParams = new StringBuilder();
	if (reportParam != null) {
		queryParams.append("report=").append(reportParam);
	}
	if (sizeParam != null) {
		if (queryParams.length() > 0) queryParams.append("&");
		queryParams.append("size=").append(sizeParam);
	}
	if (startYearParam != null) {
		if (queryParams.length() > 0) queryParams.append("&");
		queryParams.append("startYear=").append(startYearParam);
	}
	if (endYearParam != null) {
		if (queryParams.length() > 0) queryParams.append("&");
		queryParams.append("endYear=").append(endYearParam);
	}
	String queryString = queryParams.toString();
	String prefix = queryString.length() > 0 ? "&" : "";

	JasperPrint jasperPrint = (JasperPrint)session.getAttribute(ImageServlet.DEFAULT_JASPER_PRINT_SESSION_ATTRIBUTE);
	
	if (request.getParameter("reload") != null || jasperPrint == null || true)  // 强制重新加载
	{
		if ("shipments".equalsIgnoreCase(reportParam))
		{
			int size = 5000;
			try { size = Integer.parseInt(request.getParameter("size")); } catch (Exception ignore) {}
			Integer startYear = null;
			Integer endYear = null;
			try { startYear = Integer.parseInt(request.getParameter("startYear")); } catch (Exception ignore) {}
			try { endYear = Integer.parseInt(request.getParameter("endYear")); } catch (Exception ignore) {}

			File jrxml = new File(application.getRealPath("/reports/ShipmentsReport.jrxml"));
			if (!jrxml.exists())
				throw new JRRuntimeException("File ShipmentsReport.jrxml not found in /reports.");

			JasperReport jasperReport = JasperCompileManager.compileReport(jrxml.getPath());

			List<String> countries = ShipmentsDataFactory.defaultCountries();
			JRDataSource mainDataSource = ShipmentsDataFactory.buildMainCountriesDataSource(countries);
			Map subMap = (startYear != null && endYear != null)
					? ShipmentsDataFactory.buildSubDataSources(countries, size, startYear, endYear)
					: ShipmentsDataFactory.buildSubDataSources(countries, size);

			Map parameters = new HashMap();
			parameters.put("SubDataSources", subMap);

			jasperPrint = JasperFillManager.fillReport(
				jasperReport,
				parameters,
				mainDataSource
			);

			session.setAttribute(ImageServlet.DEFAULT_JASPER_PRINT_SESSION_ATTRIBUTE, jasperPrint);
		}
		else if ("detail".equalsIgnoreCase(reportParam))
		{
			try {
				int size = 100000;
				try { size = Integer.parseInt(request.getParameter("size")); } catch (Exception ignore) {}

				// 限制最大数据量以防止内存溢出
				if (size > 1_000_000) {
					size = 1_000_000;
				}

				File reportFile = new File(application.getRealPath("/reports/WebappReport.jasper"));
				if (!reportFile.exists())
					throw new JRRuntimeException("File WebappReport.jasper not found. The report design must be compiled first.");
				JasperReport jasperReport = (JasperReport)JRLoader.loadObjectFromFile(reportFile.getPath());

				Map parameters = new HashMap();
				parameters.put("ReportTitle", "高容量明细报表 (" + size + " 条记录)");
				parameters.put("BaseDir", reportFile.getParentFile());

				// 临时使用简单数据源进行测试
				java.util.List<java.util.Map> rows = new java.util.ArrayList<>(size + 1);
				String[] cities = new String[]{
					"Berne","Boston","Chicago","Dallas","Lyon",
					"New York","Oslo","Paris","San Francisco","Tokyo",
					"Beijing","Shanghai","Shenzhen","Guangzhou","Nanjing"
				};

				// 添加总计行作为第一行
				java.util.Map totalRow = new java.util.HashMap();
				totalRow.put("Id", Integer.valueOf(0));
				totalRow.put("Name", "总计");
				totalRow.put("Street", "TOTAL");
				totalRow.put("City", "全部城市");
				rows.add(totalRow);

				// 添加明细数据
				for (int i = 0; i < size; i++) {
					java.util.Map m = new java.util.HashMap();
					int id = i + 1;
					m.put("Id", Integer.valueOf(id));
					m.put("Name", "Name " + id);
					m.put("Street", (id % 2 == 0 ? "Avenue " : "Street ") + id);
					m.put("City", cities[id % cities.length]);
					rows.add(m);
				}
				JRMapCollectionDataSource dataSource = new JRMapCollectionDataSource((java.util.Collection<java.util.Map<String, ?>>)(java.util.Collection) rows);

				jasperPrint = JasperFillManager.fillReport(jasperReport, parameters, dataSource);
				session.setAttribute(ImageServlet.DEFAULT_JASPER_PRINT_SESSION_ATTRIBUTE, jasperPrint);
			} catch (Exception e) {
				out.println("DETAIL_ERROR: " + e.getClass().getName() + ": " + e.getMessage());
				java.io.PrintWriter pw = new java.io.PrintWriter(out);
				e.printStackTrace(pw);
				pw.flush();
			}
		}
		else if ("subject".equalsIgnoreCase(reportParam))
		{
			try {
				int size = 50;
				try { size = Integer.parseInt(request.getParameter("size")); } catch (Exception ignore) {}

				// 限制最大数据量以防止内存溢出
				if (size > 1000) {
					size = 1000;
				}

				File reportFile = new File(application.getRealPath("/reports/明细科目名称.jrxml"));
				if (!reportFile.exists())
					throw new JRRuntimeException("File 明细科目名称.jrxml not found. Please copy the JRXML file to the reports directory.");

				JasperReport jasperReport = JasperCompileManager.compileReport(reportFile.getPath());

				Map parameters = new HashMap();
				parameters.put("REPORT_TITLE", "明细科目名称报表 (" + size + " 条记录)");
				parameters.put("BaseDir", reportFile.getParentFile());

				// 创建明细科目模拟数据
				java.util.List<java.util.Map<String, ?>> subjectData = createSubjectData(size);
				JRMapCollectionDataSource dataSource = new JRMapCollectionDataSource((java.util.Collection<java.util.Map<String, ?>>)(java.util.Collection) subjectData);

				jasperPrint = JasperFillManager.fillReport(jasperReport, parameters, dataSource);
				session.setAttribute(ImageServlet.DEFAULT_JASPER_PRINT_SESSION_ATTRIBUTE, jasperPrint);
			} catch (Exception e) {
				out.println("SUBJECT_ERROR: " + e.getClass().getName() + ": " + e.getMessage());
				java.io.PrintWriter pw = new java.io.PrintWriter(out);
				e.printStackTrace(pw);
				pw.flush();
			}
		}
		else
		{
			File reportFile = new File(application.getRealPath("/reports/WebappReport.jasper"));
			if (!reportFile.exists())
				throw new JRRuntimeException("File WebappReport.jasper not found. The report design must be compiled first.");

			JasperReport jasperReport = (JasperReport)JRLoader.loadObjectFromFile(reportFile.getPath());

			Map parameters = new HashMap();
			parameters.put("ReportTitle", "Address Report");
			parameters.put("BaseDir", reportFile.getParentFile());
						
			jasperPrint = 
				JasperFillManager.fillReport(
					jasperReport, 
					parameters, 
					new WebappDataSource()
					);
					
			session.setAttribute(ImageServlet.DEFAULT_JASPER_PRINT_SESSION_ATTRIBUTE, jasperPrint);
		}
	}
	
	HtmlExporter exporter = new HtmlExporter();
	
	int pageIndex = 0;
	int lastPageIndex = 0;
	if (jasperPrint.getPages() != null)
	{
		lastPageIndex = jasperPrint.getPages().size() - 1;
	}

	String pageStr = request.getParameter("page");
	try
	{
		pageIndex = Integer.parseInt(pageStr);
	}
	catch(Exception e)
	{
	}
	
	if (pageIndex < 0)
	{
		pageIndex = 0;
	}

	if (pageIndex > lastPageIndex)
	{
		pageIndex = lastPageIndex;
	}
	
	StringBuffer sbuffer = new StringBuffer();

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

<html>
<meta http-equiv="Content-Type" content="text/html; charset=UTF-8">
<head>
  <style type="text/css">
    a {text-decoration: none}
  </style>
</head>
<body text="#000000" link="#000000" alink="#000000" vlink="#000000">
<table width="100%" cellpadding="0" cellspacing="0" border="0">
<tr>
  <td width="50%">&nbsp;</td>
  <td align="left">
    <hr size="1" color="#000000">
    <table width="100%" cellpadding="0" cellspacing="0" border="0">
      <tr>
        <td><a href="viewer.jsp?<%=queryString%><%=prefix%>reload=true"><img src="../images/reload.GIF" border="0"></a></td>
        <td>&nbsp;&nbsp;&nbsp;</td>
<%
	if (pageIndex > 0)
	{
%>
        <td><a href="viewer.jsp?<%=queryString%><%=prefix%>page=0"><img src="../images/first.GIF" border="0"></a></td>
        <td><a href="viewer.jsp?<%=queryString%><%=prefix%>page=<%=pageIndex - 1%>"><img src="../images/previous.GIF" border="0"></a></td>
<%
	}
	else
	{
%>
        <td><img src="../images/first_grey.GIF" border="0"></td>
        <td><img src="../images/previous_grey.GIF" border="0"></td>
<%
	}

	if (pageIndex < lastPageIndex)
	{
%>
        <td><a href="viewer.jsp?<%=queryString%><%=prefix%>page=<%=pageIndex + 1%>"><img src="../images/next.GIF" border="0"></a></td>
        <td><a href="viewer.jsp?<%=queryString%><%=prefix%>page=<%=lastPageIndex%>"><img src="../images/last.GIF" border="0"></a></td>
<%
	}
	else
	{
%>
        <td><img src="../images/next_grey.GIF" border="0"></td>
        <td><img src="../images/last_grey.GIF" border="0"></td>
<%
	}
%>
        <td style="padding-left:12px; white-space:nowrap;">
          <form action="viewer.jsp" method="get" style="display:inline;"
                onsubmit="var inp=document.getElementById('jr_page_input'); var v=inp.value; var max=parseInt(inp.max,10)||1; if(v){ var z=parseInt(v,10)-1; if(isNaN(z)){return false;} var nz=(z<0?0:(z>max-1?max-1:z)); document.getElementById('jr_page_zero').value=nz; } return true;">
            <input type="hidden" name="page" id="jr_page_zero" value="<%=pageIndex%>">
<%
  if (reportParam != null) { %><input type="hidden" name="report" value="<%=reportParam%>"><% }
  if (sizeParam != null) { %><input type="hidden" name="size" value="<%=sizeParam%>"><% }
  if (startYearParam != null) { %><input type="hidden" name="startYear" value="<%=startYearParam%>"><% }
  if (endYearParam != null) { %><input type="hidden" name="endYear" value="<%=endYearParam%>"><% }
%>
            跳转页：
            <input type="number" id="jr_page_input" value="<%=pageIndex + 1%>" min="1" max="<%=lastPageIndex + 1%>" style="width:70px;">
            / 共 <%=lastPageIndex + 1%> 页
            <button type="submit">跳转</button>
          </form>
        </td>
        <td width="100%">&nbsp;</td>
      </tr>
    </table>
    <hr size="1" color="#000000">
  </td>
  <td width="50%">&nbsp;</td>
</tr>
<tr>
  <td width="50%">&nbsp;</td>
  <td align="center">

<%=sbuffer.toString()%>

  </td>
  <td width="50%">&nbsp;</td>
</tr>
</table>
</body>
</html>
