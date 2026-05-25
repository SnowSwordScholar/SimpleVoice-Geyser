package io.github.theodoremeyer.simplevoicegeyser.core.geyser;

import de.maxhenkel.voicechat.api.Group;
import io.github.theodoremeyer.simplevoicegeyser.core.SvgCore;
import io.github.theodoremeyer.simplevoicegeyser.core.api.sender.SvgPlayer;
import io.github.theodoremeyer.simplevoicegeyser.core.commands.CommandArgs;
import io.github.theodoremeyer.simplevoicegeyser.core.managers.GroupManager;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.geysermc.cumulus.component.DropdownComponent;
import org.geysermc.cumulus.form.CustomForm;
import org.geysermc.cumulus.form.Form;
import org.geysermc.cumulus.form.SimpleForm;

import java.util.List;

import static io.github.theodoremeyer.simplevoicegeyser.core.i18n.Messages.msg;

/**
 * Handle Cumulus forms
 */
public final class FormHandler {

    /**
     * Interface to SVC Groups
     */
    private final GroupManager groupManager;

    /**
     * Entry to set up Cumulus forms
     * @param manager the Group Manager
     */
    public FormHandler(GroupManager manager) {
        this.groupManager = manager;
    }

    /**
     * Group System
     * @param player the player
     * @return whether it successfully opened
     */
    public boolean openCommand(SvgPlayer player) {
        boolean isAdmin = player.hasPermission("svg.admin");
        Form form = SimpleForm.builder()
                .title(msg("form.main.title"))
                .button(msg("form.main.groups"))
                .button(msg("form.main.setPassword"))
                .button(msg("form.main.options"))
                .optionalButton(msg("form.main.adminMenu"), isAdmin)
                .validResultHandler(response -> {
                    switch (response.clickedButtonId()) {
                        case 0 -> groups(player);
                        case 1 -> setPassword(player);
                        case 2 -> options(player);
                        case 3 -> adminMenu(player);
                    }
                })
                .build();
        GeyserHook.sendForm(player.getUniqueId(), form);
        return true;
    }

    /**
     * Creates a window for the player to easily join and create groups with desired parms
     * @param player the player to open for.
     */
    private void groups(SvgPlayer player) {
        if (!player.hasPermission("svg.vc.group")) {
            player.sendMessage(SvgCore.getPrefix() + msg("form.groups.noPermission"));
            return;
        }

        String title = msg("form.groups.title");
        Form form;
        if (groupManager.isInGroup(player)) {
            form = SimpleForm.builder()
                    .title(title)
                    .content(msg("form.groups.groupName", "name",
                            groupManager.getJoinedGroupName(player).orElse(msg("form.groups.notInGroup"))))
                    .button(msg("form.groups.invite"))
                    .button(msg("form.groups.leave"))
                    .validResultHandler(response -> {
                        switch (response.clickedButtonId()) {
                            case 0 -> {
                                // TODO needs to be in a new function
                                // Temporary
                                Form tempform = SimpleForm.builder()
                                        .title(msg("form.groups.invite"))
                                        .content(msg("form.common.workInProgress"))
                                        .build();
                                GeyserHook.sendForm(player.getUniqueId(), tempform);
                            }
                            case 1 -> groupManager.leaveGroup(player);
                        }
                    })
                    .build();
        } else {
            form = SimpleForm.builder()
                    .title(title)
                    .button(msg("form.groups.join"))
                    .button(msg("form.groups.create"))
                    .validResultHandler(response -> {
                        switch (response.clickedButtonId()) {
                            case 0 -> joinGroup(player);
                            case 1 -> createGroup(player);
                        }
                    })
                    .build();
        }
        GeyserHook.sendForm(player.getUniqueId(), form);
    }

    /**
     * Will allow user to change setting in game instead of the webserver
     * @param player the player to open for.
     */
    private static void options(SvgPlayer player) {
        // TODO
        // Do stuff like mute and turn up and down volume
        // Player information
        Form form = SimpleForm.builder()
                .title(msg("form.main.options"))
                .content(msg("form.common.workInProgress"))
                .build();
        GeyserHook.sendForm(player.getUniqueId(), form);
    }

    /**
     * Allow a bedrock player to create Groups using forms
     * @param player the player
     */
    private void createGroup(SvgPlayer player) {

        if (!player.hasPermission("svg.vc.group.create")) {
            player.sendMessage(SvgCore.getPrefix() + msg("form.create.noPermission"));
            return;
        }

        List<String> groupTypes = List.of(
                msg("form.type.open"),
                msg("form.type.normal"),
                msg("form.type.isolated")
        );
        List<String> permissionTypeNames = List.of("Open", "Normal", "Isolated");

        Form form = CustomForm.builder()
                .title(msg("form.create.title"))
                .input(msg("form.create.groupName"), msg("form.create.groupNamePlaceholder"))
                .input(msg("form.create.password"), msg("form.create.passwordOptional"))
                .dropdown(msg("form.create.groupType"), groupTypes, 0)
                .toggle(msg("form.create.persistent"))
                .validResultHandler((s, e) -> {
                    String gName = e.next();
                    String pswd = e.next();
                    int typeIndex = e.next();
                    Group.Type[] groupArray = {
                            Group.Type.OPEN,
                            Group.Type.NORMAL,
                            Group.Type.ISOLATED
                    };
                    boolean persistent = e.next();
                    String typeName = permissionTypeNames.get(typeIndex);

                    if (!groupManager.canCreate(player, typeName, persistent)) {
                        player.sendMessage(SvgCore.getPrefix() + msg("form.create.typeNoPermission"));
                        return;
                    }

                    groupManager.createGroup(player, gName, pswd, groupArray[typeIndex], persistent, false);
                })
                .build();

        GeyserHook.sendForm(player.getUniqueId(), form);
    }

    /**
     * Allow a bedrock player to join Groups using forms
     * @param player the player
     */
    private void joinGroup(SvgPlayer player) {

        DropdownComponent.@NonNull Builder dropdown = DropdownComponent.builder(msg("form.join.groupName"));
        for (String string : SvgCore.getGroupManager().getGroupNames()) {
            dropdown.option(string);
        }

        Form form = CustomForm.builder()
                .title(msg("form.join.title"))
                .dropdown(dropdown)
                .input(msg("form.create.password"), msg("form.join.password"))
                .validResultHandler(response -> {
                    int dropdownIndex = response.next();
                    String gName = groupManager.getGroupNames().get(dropdownIndex);
                    String pswd = response.asInput(1);
                    SvgCore.getGroupManager().joinGroup(player, gName, pswd);
                })
                .build();

        GeyserHook.sendForm(player.getUniqueId(), form);
    }

    /**
     * Allow a bedrock player to set their password using forms
     * @param p the player
     */
    public void setPassword(SvgPlayer p) {
        Form form = CustomForm.builder()
                .title(msg("form.password.title"))
                .input(msg("form.password.input"), msg("form.password.placeholder"))
                .validResultHandler((e) -> {
                    String password = e.next();

                    SvgCore.getPasswordManager().setPassword(p, password);
                })
                .build();
        GeyserHook.sendForm(p.getUniqueId(), form);
    }

    /**
     * The admin menu
     * @param p the player that uses admin
     */
    public void adminMenu(SvgPlayer p) {
        DropdownComponent.@NonNull Builder dropdown = DropdownComponent.builder(msg("form.admin.commands"));
        dropdown.option(msg("form.admin.reloadConfig"));
        dropdown.option(msg("form.admin.checkUpdates"));

        Form form = CustomForm.builder()
                .title(msg("form.admin.title"))
                .label(msg("form.admin.selectCommand"))
                .dropdown(dropdown)
                .validResultHandler((e) -> {
                    switch ((int) e.next()) {
                        case 0 -> SvgCore.getCommand().execute(new CommandArgs("reload", p));
                        case 1 -> SvgCore.getCommand().execute(new CommandArgs("checkUpdate", p));
                    }
                })
                .build();
        GeyserHook.sendForm(p.getUniqueId(), form);
    }
}
