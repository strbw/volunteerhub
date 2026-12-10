VOLUNTEERHUB - BỘ FILE GIAI ĐOẠN 2
==================================
Cách áp dụng (người A):
1. Giải nén zip này.
2. Copy TOÀN BỘ nội dung vào thư mục dự án C:\dev\volunteerhub, chọn "Replace/Merge"
   (pom.xml, web.xml, HealthServlet sẽ bị ghi đè - đó là điều mong muốn).
3. Eclipse: chuột phải project -> Refresh (F5), rồi Maven -> Update Project (Force Update).
4. Làm tiếp theo hướng dẫn trong chat.

Nội dung:
  database/schema.sql, seed.sql, optional_app_user.sql
  src/main/java/...   (config, model, dao, service, controller, filter, listener, util)
  src/main/resources/logback.xml
  src/main/webapp/... (web.xml, tags/layout.tag, views/home.jsp, views/error/*, assets/css)
  volunteerhub.properties.example  (copy thành C:\Users\<ten>\volunteerhub.properties)
  gitignore-additions.txt          (dán vào cuối .gitignore)

Tài khoản mẫu (mật khẩu chung: Vh@12345):
  admin@vh.com | org@vh.com | org2@vh.com | vol@vh.com | vol2@vh.com | vol3@vh.com
