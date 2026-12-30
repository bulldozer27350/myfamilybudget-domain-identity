package com.moe.myfamilybudget.domain.identity.api.invitation;

import com.moe.myfamilybudget.domain.identity.api.EmailAddress;
import com.moe.myfamilybudget.domain.identity.api.IdentityUser;
import com.moe.myfamilybudget.domain.identity.api.UserWorkspace;
import java.util.List;
import java.util.UUID;

public interface WorkspaceInvitationService {

    CreatedInvitation createInvitation(UUID workspaceId, UUID invitedByUserId, EmailAddress targetEmail);

    AcceptedInvitation acceptInvitation(String rawToken, EmailAddress email, String passwordHash);

    WorkspaceInvitation revokeInvitation(UUID workspaceId, UUID revokedByUserId, UUID invitationId);

    List<WorkspaceInvitation> listInvitations(UUID workspaceId);

    record CreatedInvitation(WorkspaceInvitation invitation, String rawToken) {
    }

    record AcceptedInvitation(WorkspaceInvitation invitation, IdentityUser user, UserWorkspace membership) {
    }
}
