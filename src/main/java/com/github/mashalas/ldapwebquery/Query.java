/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/JSP_Servlet/Servlet.java to edit this template
 */
package com.github.mashalas.ldapwebquery;

/*
ssh -L localhost:3891:ldap.forumsys.com:389 user@sshserver
http://localhost:8080/LDAPWebQuery/Query?class=person&name=uid&value=einstein
http://localhost:8080/LDAPWebQuery/Query?class=person&name=uid&value=*e*
*/

import jakarta.servlet.ServletConfig;
import java.io.IOException;
import java.io.PrintWriter;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.FileNotFoundException;
import java.util.ArrayList;
import java.util.Hashtable;
import javax.naming.Context;
import javax.naming.NamingEnumeration;
import javax.naming.NamingException;
import javax.naming.directory.Attributes;
import javax.naming.directory.DirContext;
import javax.naming.directory.InitialDirContext;
import javax.naming.directory.SearchControls;
import javax.naming.directory.SearchResult;

/**
 *
 * @author alexey
 */
@WebServlet(name = "Query", urlPatterns = {"/Query"})
public class Query extends HttpServlet {
    public static final String CONFIG_ENV_NAME = "LDAP_WEB_QUERY_CONFIG";
    public static final String CONFIG_DEFAULT_FILE_NAME = "LDAPWebQuery.properties";
    
    protected String webAppRootDir = null;
    protected String configFilePath = null;
    
    protected String configFile;
    protected String url;
    protected String principal;
    protected String credentials;
    protected String search_base;
    
    DirContext ctx;

    /**
     * Processes requests for both HTTP <code>GET</code> and <code>POST</code>
     * methods.
     *
     * @param request servlet request
     * @param response servlet response
     * @throws ServletException if a servlet-specific error occurs
     * @throws IOException if an I/O error occurs
     */
    protected void processRequest(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        
        //response.setContentType("text/html;charset=UTF-8");
        response.setContentType("text/plain;charset=UTF-8");        
        
        try (PrintWriter out = response.getWriter()) {
            if (this.ctx == null) {
                out.println("Not connected to ldap");
            }
            else {
                String ldapObjectClass = request.getParameter("class");
                String ldapAttrName = request.getParameter("name");
                String ldapAttrValue = request.getParameter("value");
                String ldapReturnAttrName = request.getParameter("return");
                String[] found = this.search(this.ctx, this.search_base, ldapObjectClass, ldapAttrName, ldapAttrValue, ldapReturnAttrName);
                out.println(String.valueOf(found.length));
                for (int i=0; i<found.length; i++) {
                    out.println(found[i]);
                }
            }
            
            /* TODO output your page here. You may use following sample code. */
            /*out.println("<!DOCTYPE html>");
            out.println("<html>");
            out.println("<head>");
            out.println("<title>Servlet Query</title>");
            out.println("</head>");
            out.println("<body>");
            out.println("<h1>Servlet Query at " + request.getContextPath() + "</h1>");
            out.println("</body>");
            out.println("</html>");*/
        }
        catch (NamingException ex) {
            //out.println("NamingException");
        }
    }

    // <editor-fold defaultstate="collapsed" desc="HttpServlet methods. Click on the + sign on the left to edit the code.">
    /**
     * Handles the HTTP <code>GET</code> method.
     *
     * @param request servlet request
     * @param response servlet response
     * @throws ServletException if a servlet-specific error occurs
     * @throws IOException if an I/O error occurs
     */
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        processRequest(request, response);
    }

    /**
     * Handles the HTTP <code>POST</code> method.
     *
     * @param request servlet request
     * @param response servlet response
     * @throws ServletException if a servlet-specific error occurs
     * @throws IOException if an I/O error occurs
     */
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        processRequest(request, response);
    }

    /**
     * Returns a short description of the servlet.
     *
     * @return a String containing servlet description
     */
    @Override
    public String getServletInfo() {
        return "Short description";
    }// </editor-fold>
    
    public static String removeEndingSlashes(String s) {
        StringBuilder sb = new StringBuilder(s);
        while (sb.length() > 0 && (sb.charAt(sb.length()-1) == '/' || sb.charAt(sb.length()-1) == '\\'))
            sb.deleteCharAt(sb.length()-1);        
        return sb.toString();
    }

    //public void init(ServletConfig config) throws ServletException {
    public void init() throws ServletException {
        //super.init(config);
        super.init();
        //this.webAppRootDir = this.getServletContext().getRealPath(java.io.File.separator); //webAppRootDir: [/mnt/lindata/sources/java/servlets/vecheweb/target/vecheweb-1.0-SNAPSHOT/]
        this.webAppRootDir = Query.removeEndingSlashes(
                this.getServletContext().getRealPath(java.io.File.separator)
        );
        System.out.println("webAppRootDir:" + this.webAppRootDir);
        
        this.configFilePath = this.getConfigFilePath(this.webAppRootDir);
        System.out.println("configFilePath:" + this.configFilePath);
        
        this.readConfig(this.configFilePath);
        System.out.println("url:" + this.url);
        System.out.println("principal:" + this.principal);
        System.out.println("credentials:" + this.credentials);
        System.out.println("search_base:" + this.search_base);
        
        try {
            this.ctx = Query.getContext(this.url, this.principal, this.credentials);
            System.out.println("connected");
        } catch (NamingException ex) {
            ex.printStackTrace();
            //System.getLogger(Query.class.getName()).log(System.Logger.Level.ERROR, (String) null, ex);
        }
        System.out.println("init complete");
    }
    
    protected String getConfigFilePath(String webAppRootDir) {
        String result = null;
        if (result == null && System.getenv(Query.CONFIG_ENV_NAME) != null)
            result = System.getenv(Query.CONFIG_ENV_NAME); //путь к файлу с настройками задан в переменной стреды
        //в переменной среды путь к файлу настроек не задан - определить из каталога от куда запущено приложение
        if (result == null && webAppRootDir != null)
            result = webAppRootDir + java.io.File.separator + "WEB-INF" + java.io.File.separator + CONFIG_DEFAULT_FILE_NAME;
        return result;
    }
    
    protected void readConfig(String filename) {
        java.util.Properties props = new java.util.Properties();
        try {
            props.load(new java.io.FileInputStream(filename));
            this.url = props.getProperty("url");
            this.principal = props.getProperty("principal");
            this.credentials = props.getProperty("credentials");
            this.search_base = props.getProperty("search_base");
        }
        catch (FileNotFoundException ex) {
            ex.printStackTrace();
        }
        catch (java.io.IOException ex) {
            ex.printStackTrace();
        }
    }
    
    public static DirContext getContext(String url, String principal, String credentials) throws NamingException {
        //https://www.forumsys.com/2022/05/10/online-ldap-test-server/
        
        //final String url = "ldap://localhost:389";
        //final String url = "ldap://localhost:3891";
        
        //final String principal = "uid=admin,ou=system";
        //final String principal = "cn=read-only-admin,dc=example,dc=com";
        
        //final String credentials = "secret";
        //final String credentials = "password";
        
        Hashtable<String, String> env = new Hashtable<>();
        env.put(Context.INITIAL_CONTEXT_FACTORY, "com.sun.jndi.ldap.LdapCtxFactory");
        env.put(Context.PROVIDER_URL, url);
        env.put(Context.SECURITY_AUTHENTICATION, "simple");
        env.put(Context.SECURITY_PRINCIPAL, principal);
        env.put(Context.SECURITY_CREDENTIALS, credentials);

        DirContext ctx = new InitialDirContext(env);
        System.out.println("connected to " + url + " as " + principal);
        return ctx;
    }
    
    /**
     * Искать в ldap-каталоге объект(ы) по значению атрибута
     * @param ctx подключение к ldap-каталогу полученное из метода connect
     * @param ldapSearchBase корневой уровень иерархии, начиная с которого выполнять поиск, например, OU=ORGSTRUCT,DC=EXAMPLE,DC=COM
     * @param objectClass объекты какого класса искать, например, одно из: user, person, server, printer и т.д.
     * @param seekAttrName имя атрибута поиска, например: name, employeeID и т.д.
     * @param seekAttrValue значение атрибута поиска
     * @param returnAttrName значения каких атрибутов возвращать. Если пустая строка - вернуть common name (CN)
     * @return массив строк со значениями из returnAttrName (или массив CN, если returnAttrName - пустая строка)
     * @throws NamingException 
     */
    public String[] search(DirContext ctx, String ldapSearchBase, String objectClass, String seekAttrName, String seekAttrValue, String returnAttrName) throws NamingException {
        //String searchFilter = "(&(objectClass=user)(employeeID=1234567))";
        String searchFilter = "(&(objectClass=" + objectClass + ")(" + seekAttrName + "=" + seekAttrValue + "))";
        SearchControls searchControls = new SearchControls();
        searchControls.setSearchScope(SearchControls.SUBTREE_SCOPE);
        NamingEnumeration<SearchResult> results = ctx.search(ldapSearchBase, searchFilter, searchControls);
        ArrayList<String> found = new ArrayList<>();
        
        while (results.hasMoreElements()) {
            // Each item is a SearchResult object
            SearchResult match = (SearchResult) results.nextElement();
            
            if (returnAttrName == null || returnAttrName.length() == 0) {
                //не указано имя атрибута, значение которого надо получить - вернуть полный путь к объекту (common name)
                found.add(match.getName());
            }
            else {
                //получить значение атрибута, имя которого указано в переменной returnAttrName
                Attributes attrs = match.getAttributes();
                found.add(
                    attrs.get(returnAttrName).toString()
                    //Tools.removePrefixFromString(attrs.get(returnAttrName).toString(), returnAttrName + ": ")
                );
            }
        }
        return found.toArray(new String[0]);
    }    
    
}
