package com.baileybakery.service;

import org.springframework.stereotype.Service;
import javax.naming.NamingEnumeration;
import javax.naming.directory.*;
import java.util.ArrayList;
import java.util.Hashtable;
import java.util.List;

@Service
public class StaffDirectoryService {

    private static final String LDAP_URL = "ldap://ldap.baileybakery.internal:389";

    public List<String> findStaff(String name) throws Exception {
        Hashtable<String, String> env = new Hashtable<>();
        env.put(javax.naming.Context.INITIAL_CONTEXT_FACTORY,
                "com.sun.jndi.ldap.LdapCtxFactory");
        env.put(javax.naming.Context.PROVIDER_URL, LDAP_URL);

        String filter = "(&(objectClass=person)(cn=" + name + "))";
        DirContext ctx = new InitialDirContext(env);
        NamingEnumeration<SearchResult> results =
            ctx.search("ou=staff", filter, new SearchControls());

        List<String> staff = new ArrayList<>();
        while (results.hasMore()) {
            staff.add(results.next().getAttributes().get("cn").get().toString());
        }
        ctx.close();
        return staff;
    }
}
