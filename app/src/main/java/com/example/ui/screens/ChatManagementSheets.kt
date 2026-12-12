package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ContactDoc
import com.example.data.ConversationUiModel
import com.example.data.DirectoryHandleDoc
import com.example.data.ModelUtils
import com.example.data.PresenceDoc
import com.example.data.UserProfileDoc
import com.example.ui.components.AvatarBadge

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewChatBottomSheet(
    contacts: List<ContactDoc>,
    lookupLoading: Boolean,
    lookupResult: DirectoryHandleDoc?,
    lookupChecked: Boolean,
    onDismiss: () -> Unit,
    onLookupHandle: (String) -> Unit,
    onSaveContact: (DirectoryHandleDoc) -> Unit,
    onStartDirectChat: (ContactDoc) -> Unit,
    onCreateGroup: (title: String, members: List<ContactDoc>) -> Unit
) {
    var isGroup by remember { mutableStateOf(false) }
    var groupTitle by remember { mutableStateOf("") }
    var lookupQuery by remember { mutableStateOf("") }
    val selectedMemberUids = remember { mutableStateListOf<String>() }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Text(
                text = if (isGroup) stringResource(R.string.new_group) else stringResource(R.string.new_chat),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilterChip(
                    selected = !isGroup,
                    onClick = { isGroup = false },
                    label = { Text(stringResource(R.string.direct_chat)) },
                    leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
                FilterChip(
                    selected = isGroup,
                    onClick = { isGroup = true },
                    label = { Text(stringResource(R.string.group_chat)) },
                    leadingIcon = { Icon(Icons.Filled.Group, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
            }
            Spacer(modifier = Modifier.height(12.dp))

            if (isGroup) {
                OutlinedTextField(
                    value = groupTitle,
                    onValueChange = { groupTitle = it },
                    label = { Text(stringResource(R.string.group_subject_hint)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("new_chat_name_input")
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.select_members_label, selectedMemberUids.size),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                if (contacts.isEmpty()) {
                    Text(
                        text = stringResource(R.string.empty_contacts_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 240.dp)) {
                        items(contacts, key = { it.contactUid }) { contact ->
                            val isChecked = contact.contactUid in selectedMemberUids
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        if (isChecked) selectedMemberUids.remove(contact.contactUid)
                                        else selectedMemberUids.add(contact.contactUid)
                                    }
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = isChecked,
                                    onCheckedChange = { checked ->
                                        if (checked) selectedMemberUids.add(contact.contactUid)
                                        else selectedMemberUids.remove(contact.contactUid)
                                    }
                                )
                                AvatarBadge(
                                    initials = ModelUtils.buildInitials(contact.displayName),
                                    colorHex = contact.avatarColorHex,
                                    photoUrl = contact.photoUrl,
                                    size = 36.dp
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = contact.displayName,
                                    style = MaterialTheme.typography.bodyLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = {
                        val chosen = contacts.filter { it.contactUid in selectedMemberUids }
                        onCreateGroup(groupTitle, chosen)
                    },
                    enabled = groupTitle.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("create_chat_submit_button")
                ) {
                    Text(stringResource(R.string.create_group_btn))
                }
            } else {
                // Direct Chat: inline find-by-handle + saved contacts list
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = lookupQuery,
                        onValueChange = { lookupQuery = it },
                        placeholder = { Text(stringResource(R.string.handle_search_hint)) },
                        singleLine = true,
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("sheet_contact_lookup_input")
                    )
                    Button(
                        onClick = { onLookupHandle(lookupQuery) },
                        enabled = lookupQuery.trim().length >= 3 && !lookupLoading,
                        modifier = Modifier.height(52.dp)
                    ) {
                        if (lookupLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text(stringResource(R.string.find_contact_btn))
                        }
                    }
                }

                if (lookupResult != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AvatarBadge(
                                initials = ModelUtils.buildInitials(lookupResult.displayName),
                                colorHex = ModelUtils.pickAvatarColor(lookupResult.displayName),
                                photoUrl = lookupResult.photoUrl,
                                size = 40.dp
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(lookupResult.displayName, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    lookupResult.handle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            TextButton(onClick = {
                                onSaveContact(lookupResult)
                                lookupQuery = ""
                            }) {
                                Text(stringResource(R.string.add_to_contacts))
                            }
                        }
                    }
                } else if (lookupChecked && !lookupLoading) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.contact_not_found),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "${stringResource(R.string.contacts_title)} (${contacts.size})",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))

                if (contacts.isEmpty()) {
                    Text(
                        text = stringResource(R.string.empty_contacts_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 16.dp)
                    )
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 260.dp)) {
                        items(contacts, key = { it.contactUid }) { contact ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onStartDirectChat(contact) }
                                    .padding(vertical = 8.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AvatarBadge(
                                    initials = ModelUtils.buildInitials(contact.displayName),
                                    colorHex = contact.avatarColorHex,
                                    photoUrl = contact.photoUrl,
                                    size = 42.dp
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(contact.displayName, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        contact.about.ifBlank { contact.handle },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupInfoBottomSheet(
    conversation: ConversationUiModel,
    currentUserId: String,
    userProfile: UserProfileDoc,
    contacts: List<ContactDoc>,
    presenceMap: Map<String, PresenceDoc>,
    onDismiss: () -> Unit,
    onRenameGroup: (String) -> Unit,
    onAddMembers: (List<ContactDoc>) -> Unit,
    onRemoveMember: (String) -> Unit,
    onLeaveGroup: () -> Unit
) {
    val doc = conversation.doc
    val isAdmin = currentUserId in doc.adminUids
    var groupName by remember(doc.id, doc.title) { mutableStateOf(doc.title) }
    val contactByUid = remember(contacts) { contacts.associateBy { it.contactUid } }
    val addableContacts = remember(contacts, doc.memberUids) {
        contacts.filter { it.contactUid !in doc.memberUids }
    }
    var showAddSection by remember { mutableStateOf(false) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AvatarBadge(
                    initials = ModelUtils.buildInitials(doc.title),
                    colorHex = doc.avatarColorHex,
                    isGroup = true,
                    size = 52.dp
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = doc.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.members_count, doc.memberUids.size),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (isAdmin) {
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = groupName,
                        onValueChange = { groupName = it },
                        label = { Text(stringResource(R.string.rename_group_hint)) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = { onRenameGroup(groupName) },
                        enabled = groupName.isNotBlank() && groupName.trim() != doc.title,
                        modifier = Modifier.height(52.dp)
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = stringResource(R.string.save_btn))
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.members_count, doc.memberUids.size),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (isAdmin && addableContacts.isNotEmpty()) {
                    TextButton(onClick = { showAddSection = !showAddSection }) {
                        Text(stringResource(R.string.add_members_btn))
                    }
                }
            }

            if (showAddSection && addableContacts.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        addableContacts.forEach { candidate ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AvatarBadge(
                                    initials = ModelUtils.buildInitials(candidate.displayName),
                                    colorHex = candidate.avatarColorHex,
                                    photoUrl = candidate.photoUrl,
                                    size = 34.dp
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = candidate.displayName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = { onAddMembers(listOf(candidate)) }) {
                                    Text(stringResource(R.string.add_to_contacts))
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            doc.memberUids.forEach { uid ->
                val presence = presenceMap[uid]
                val contact = contactByUid[uid]
                val displayName = when (uid) {
                    currentUserId -> "${userProfile.displayName} (${stringResource(R.string.you_label)})"
                    else -> presence?.displayName?.ifBlank { null }
                        ?: contact?.displayName?.ifBlank { null }
                        ?: "Member ${uid.take(6)}"
                }
                val isOnline = if (uid == currentUserId) true else presence?.online == true
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AvatarBadge(
                        initials = ModelUtils.buildInitials(displayName),
                        colorHex = contact?.avatarColorHex ?: ModelUtils.pickAvatarColor(displayName),
                        isOnline = isOnline,
                        photoUrl = if (uid == currentUserId) userProfile.photoUrl else presence?.photoUrl ?: contact?.photoUrl,
                        size = 40.dp
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = displayName,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (uid in doc.adminUids) {
                            Text(
                                text = stringResource(R.string.admin_badge),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    if (isAdmin && uid != currentUserId) {
                        TextButton(onClick = { onRemoveMember(uid) }) {
                            Text(
                                text = stringResource(R.string.remove_member),
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedButton(
                onClick = onLeaveGroup,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("leave_group_button")
            ) {
                Text(stringResource(R.string.leave_group))
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CallPickerSheet(
    contacts: List<ContactDoc>,
    conversations: List<ConversationUiModel>,
    onDismiss: () -> Unit,
    onStartCall: (
        conversationId: String,
        contactUid: String,
        title: String,
        initials: String,
        colorHex: Long,
        isVideo: Boolean
    ) -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Text(
                text = stringResource(R.string.select_contact_to_call),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(12.dp))
            val dmConvos = remember(conversations) { conversations.filter { !it.doc.group } }
            if (contacts.isEmpty() && dmConvos.isEmpty()) {
                Text(
                    text = stringResource(R.string.empty_contacts_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 24.dp)
                )
            } else {
                LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
                    if (contacts.isNotEmpty()) {
                        items(contacts, key = { it.contactUid }) { contact ->
                            val matchingConvoId = dmConvos.firstOrNull { it.peerUid == contact.contactUid }?.doc?.id ?: ""
                            CallTargetRow(
                                title = contact.displayName,
                                initials = ModelUtils.buildInitials(contact.displayName),
                                colorHex = contact.avatarColorHex,
                                photoUrl = contact.photoUrl,
                                onVoiceCall = {
                                    onStartCall(
                                        matchingConvoId,
                                        contact.contactUid,
                                        contact.displayName,
                                        ModelUtils.buildInitials(contact.displayName),
                                        contact.avatarColorHex,
                                        false
                                    )
                                },
                                onVideoCall = {
                                    onStartCall(
                                        matchingConvoId,
                                        contact.contactUid,
                                        contact.displayName,
                                        ModelUtils.buildInitials(contact.displayName),
                                        contact.avatarColorHex,
                                        true
                                    )
                                }
                            )
                        }
                    } else {
                        items(dmConvos, key = { it.doc.id }) { convo ->
                            CallTargetRow(
                                title = convo.displayTitle,
                                initials = ModelUtils.buildInitials(convo.displayTitle),
                                colorHex = convo.doc.avatarColorHex,
                                photoUrl = convo.peerPhotoUrl,
                                onVoiceCall = {
                                    onStartCall(
                                        convo.doc.id,
                                        convo.peerUid ?: convo.doc.id,
                                        convo.displayTitle,
                                        ModelUtils.buildInitials(convo.displayTitle),
                                        convo.doc.avatarColorHex,
                                        false
                                    )
                                },
                                onVideoCall = {
                                    onStartCall(
                                        convo.doc.id,
                                        convo.peerUid ?: convo.doc.id,
                                        convo.displayTitle,
                                        ModelUtils.buildInitials(convo.displayTitle),
                                        convo.doc.avatarColorHex,
                                        true
                                    )
                                }
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun CallTargetRow(
    title: String,
    initials: String,
    colorHex: Long,
    photoUrl: String?,
    onVoiceCall: () -> Unit,
    onVideoCall: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AvatarBadge(
            initials = initials,
            colorHex = colorHex,
            photoUrl = photoUrl,
            size = 44.dp
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        IconButton(onClick = onVoiceCall) {
            Icon(
                imageVector = Icons.Filled.Call,
                contentDescription = stringResource(R.string.voice_call_cd),
                tint = MaterialTheme.colorScheme.primary
            )
        }
        IconButton(onClick = onVideoCall) {
            Icon(
                imageVector = Icons.Filled.Videocam,
                contentDescription = stringResource(R.string.video_call_cd),
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }
}
