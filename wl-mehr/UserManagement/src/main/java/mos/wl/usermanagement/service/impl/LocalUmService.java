/*
package mos.wl.usermanagement.service.impl;

import mos.wl.usermanagement.service.UmService;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

@Service
@Profile("!prod") // اگر در حالت prod نباشیم، این فعال می‌شود
public class LocalUmService implements UmService {
    @Override public void createUser(String u, String p, String d) { System.out.println("MOCK: Created user " + u); }
    @Override public void resetPasswordAsAdmin(String u, String p) { System.out.println("MOCK: Reset password for " + u); }
    @Override public void deleteUser(String u) { System.out.println("MOCK: Deleted user " + u); }
    @Override public void createGroup(String g, String d) { System.out.println("MOCK: Created group " + g); }
    @Override public void deleteGroup(String g) { System.out.println("MOCK: Deleted group " + g); }
    @Override public void addUserToGroup(String g, String u) { System.out.println("MOCK: Added " + u + " to " + g); }
    @Override public void removeUserFromGroup(String g, String u) { System.out.println("MOCK: Removed " + u + " from " + g); }
}
*/
