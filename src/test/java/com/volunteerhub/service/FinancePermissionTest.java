package com.volunteerhub.service;
import com.volunteerhub.dto.SessionUser;
import com.volunteerhub.model.FinanceCampaign;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class FinancePermissionTest {
    private SessionUser user(long id,String role) { return new SessionUser(id,"Test","test@example.com",role); }
    @Test void onlyAdminOrOwningOrganizationCanManage() {
        FinanceCampaign c = new FinanceCampaign(); c.setOwnerId(2);
        assertDoesNotThrow(()->FinanceService.requireOwner(user(1,"ADMIN"),c));
        assertDoesNotThrow(()->FinanceService.requireOwner(user(2,"ORG"),c));
        assertThrows(SecurityException.class,()->FinanceService.requireOwner(user(3,"ORG"),c));
        assertThrows(SecurityException.class,()->FinanceService.requireOwner(user(2,"VOLUNTEER"),c));
        assertThrows(SecurityException.class,()->FinanceService.requireOwner(null,c));
    }
}
