package com.offsec.nethunter;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.util.DisplayMetrics;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.view.WindowMetrics;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.VideoView;

import android.provider.Settings;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.RawRes;
import androidx.annotation.StringRes;
import androidx.core.view.MenuProvider;
import androidx.fragment.app.Fragment;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.offsec.nethunter.bridge.Bridge;
import com.offsec.nethunter.utils.NhPaths;
import com.offsec.nethunter.utils.ShellExecuter;
import com.offsec.nethunter.widget.ExpandableChoiceView;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class SettingsFragment extends Fragment {
    private static final String TAG = "SettingsFragment";
    private Activity activity;
    private static final String ARG_SECTION_NUMBER = "section_number";
    private static final String PREF_FILE = "com.offsec.nethunter";
    private SharedPreferences sharedpreferences;

    private enum BootAnimation {
        CLASSIC(R.string.settings_animation_classic, R.raw.boot_classic, "src"),
        BURNING(R.string.settings_animation_burning, R.raw.boot_mk, "src_mk"),
        KALI(R.string.settings_animation_kali, R.raw.boot_kali, "src_kali"),
        CTOS(R.string.settings_animation_ctos, R.raw.boot_ctos, "src_ctos"),
        GLITCH(R.string.settings_animation_glitch, R.raw.boot_glitch, "src_glitch");

        @StringRes final int nameRes;
        @RawRes final int previewRes;
        final String sourceDirectory;

        BootAnimation(@StringRes int nameRes, @RawRes int previewRes, String sourceDirectory) {
            this.nameRes = nameRes;
            this.previewRes = previewRes;
            this.sourceDirectory = sourceDirectory;
        }
    }

    public SettingsFragment() {
        // Required empty public constructor
    }

    private boolean hasStoragePermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            boolean granted = Environment.isExternalStorageManager();
            Log.d(TAG, "MANAGE_EXTERNAL_STORAGE permission check: " + (granted ? "GRANTED" : "DENIED"));
            return granted;
        } else {
            boolean readGranted = false;
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
                readGranted = requireContext().checkSelfPermission(android.Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED;
            }
            boolean writeGranted = false;
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
                writeGranted = requireContext().checkSelfPermission(android.Manifest.permission.WRITE_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED;
            }
            Log.d(TAG, "READ/WRITE_EXTERNAL_STORAGE permission check: " + (readGranted && writeGranted ? "GRANTED" : "DENIED"));
            return readGranted && writeGranted;
        }
    }

    private void requestStoragePermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Log.d(TAG, "Requesting MANAGE_EXTERNAL_STORAGE permission");
            Intent intent = new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION);
            intent.setData(Uri.parse("package:" + requireContext().getPackageName()));
            startActivity(intent);
        } else {
            Log.d(TAG, "Requesting READ/WRITE_EXTERNAL_STORAGE permissions");
            ActivityResultLauncher<String[]> storagePermissionLauncher = registerForActivityResult(
                    new ActivityResultContracts.RequestMultiplePermissions(),
                    result -> {
                        boolean readGranted = Boolean.TRUE.equals(result.getOrDefault(android.Manifest.permission.READ_EXTERNAL_STORAGE, false));
                        boolean writeGranted = Boolean.TRUE.equals(result.getOrDefault(android.Manifest.permission.WRITE_EXTERNAL_STORAGE, false));
                        if (readGranted && writeGranted) {
                            Log.d(TAG, "READ/WRITE_EXTERNAL_STORAGE permissions granted");
                        } else {
                            Log.d(TAG, "READ/WRITE_EXTERNAL_STORAGE permissions denied");
                            Toast.makeText(requireContext(), "Storage permissions are required for this feature.", Toast.LENGTH_SHORT).show();
                        }
                    });
            storagePermissionLauncher.launch(new String[]{
                    android.Manifest.permission.READ_EXTERNAL_STORAGE,
                    android.Manifest.permission.WRITE_EXTERNAL_STORAGE
            });
        }
    }

    public static SettingsFragment newInstance(int sectionNumber) {
        SettingsFragment fragment = new SettingsFragment();
        Bundle args = new Bundle();
        args.putInt(ARG_SECTION_NUMBER, sectionNumber);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        activity = getActivity();
        if (activity != null) {
            sharedpreferences = activity.getSharedPreferences(PREF_FILE, Context.MODE_PRIVATE);
        }
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        requireActivity().addMenuProvider(new MenuProvider() {
            @Override
            public void onCreateMenu(@NonNull Menu menu, @NonNull MenuInflater menuInflater) {
                menuInflater.inflate(R.menu.settings, menu);
            }

            @Override
            public boolean onMenuItemSelected(@NonNull MenuItem item) {
                if (item.getItemId() != R.id.settings_animation_tools) return false;
                showAnimationTools();
                return true;
            }
        }, getViewLifecycleOwner());
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        if (container == null) {
            Log.e("SettingsFragment", "Container is null. Cannot inflate layout.");
            return null;
        }

        final View rootView = inflater.inflate(R.layout.settings, container, false);

        // Check and request MANAGE_EXTERNAL_STORAGE for Android 33+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (!hasStoragePermission()) {
                requestStoragePermission();
            }
        }

        BootAnimation[] animations = BootAnimation.values();
        String[] animationNames = new String[animations.length];
        for (int i = 0; i < animations.length; i++) {
            animationNames[i] = getString(animations[i].nameRes);
        }

        ExpandableChoiceView animationSelector = rootView.findViewById(R.id.animation_spinner);
        animationSelector.setAdapter(new ArrayAdapter<>(requireContext(),
                R.layout.home_choice_selected_item, animationNames));

        VideoView preview = rootView.findViewById(R.id.videoView);
        View previewFrame = rootView.findViewById(R.id.pre_view);
        CompoundButton previewToggle = rootView.findViewById(R.id.preview_checkbox);
        preview.setOnPreparedListener(player -> player.setLooping(true));
        previewToggle.setOnCheckedChangeListener((button, checked) -> {
            if (checked) {
                previewFrame.setVisibility(View.VISIBLE);
                int position = Math.max(0, animationSelector.getSelectedItemPosition());
                playPreview(preview, animations[position]);
            } else {
                preview.stopPlayback();
                previewFrame.setVisibility(View.GONE);
            }
        });
        animationSelector.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View item, int position, long id) {
                if (previewToggle.isChecked()) {
                    playPreview(preview, animations[position]);
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                // The list always contains the built-in animations.
            }
        });

        CompoundButton convertToggle = rootView.findViewById(R.id.convert);
        View sourceResolution = rootView.findViewById(R.id.settings_source_resolution);
        convertToggle.setOnCheckedChangeListener((button, checked) ->
                sourceResolution.setVisibility(checked ? View.VISIBLE : View.GONE));

        EditText imageWidth = rootView.findViewById(R.id.image_width);
        EditText imageHeight = rootView.findViewById(R.id.image_height);
        EditText finalWidth = rootView.findViewById(R.id.final_width);
        EditText finalHeight = rootView.findViewById(R.id.final_height);
        rootView.findViewById(R.id.imageresminus).setOnClickListener(
                v -> stepResolution(imageWidth, imageHeight, -1));
        rootView.findViewById(R.id.imageresplus).setOnClickListener(
                v -> stepResolution(imageWidth, imageHeight, 1));
        rootView.findViewById(R.id.finalresminus).setOnClickListener(
                v -> stepResolution(finalWidth, finalHeight, -1));
        rootView.findViewById(R.id.finalresplus).setOnClickListener(
                v -> stepResolution(finalWidth, finalHeight, 1));

        // Screen size
        int screen_height, screen_width;
        WindowManager wm = (WindowManager) activity.getSystemService(Context.WINDOW_SERVICE);
        if (Build.VERSION.SDK_INT >= 30) {
            WindowMetrics windowMetrics = wm.getCurrentWindowMetrics();
            screen_height = windowMetrics.getBounds().height();
            screen_width = windowMetrics.getBounds().width();
        } else {
            // Use Resources display metrics for legacy devices to avoid deprecated Display APIs
            DisplayMetrics displaymetrics = getResources().getDisplayMetrics();
            screen_height = displaymetrics.heightPixels;
            screen_width = displaymetrics.widthPixels;
        }
        final TextView ScreenSize = rootView.findViewById(R.id.screen_size);
        ScreenSize.setText(getString(R.string.settings_resolution_value, screen_width, screen_height));

        // Bootanimation path
        EditText BootanimationPath = rootView.findViewById(R.id.bootanimation_path);
        ShellExecuter exe = new ShellExecuter();
        final String FIND_BOOTANIMATION_CMD = "find /product /vendor /system -name \"*ootanimation.zip\"";
        final String FIND_BOOTANIMATION_MOUNT_CMD = "mount | grep ootanimation";
        String bootanimation_path = exe.RunAsRootOutput(FIND_BOOTANIMATION_CMD);
        String bootanimation_mount = exe.RunAsRootOutput(FIND_BOOTANIMATION_MOUNT_CMD);

        if (bootanimation_path.isEmpty()) {
            BootanimationPath.setText(R.string.settings_bootanimation_path);
        } else {
            BootanimationPath.setText(bootanimation_path);
        }

        if (!bootanimation_mount.isEmpty()) {
            Toast.makeText(requireActivity().getApplicationContext(), "Magisk bootanimation detected", Toast.LENGTH_SHORT).show();
        }

        // Make bootanimation
        Button MakeBootAnimationButton = rootView.findViewById(R.id.make_bootanimation);
        EditText fps = rootView.findViewById(R.id.fps);
        addClickListener(MakeBootAnimationButton, v -> {
            if (!sharedpreferences.getBoolean("animation_setup_done", false)) {
                showAnimationSetup();
                return;
            }
            int width = positiveNumber(finalWidth);
            if (width == 0) return;
            int height = positiveNumber(finalHeight);
            if (height == 0) return;
            int frameRate = positiveNumber(fps);
            if (frameRate == 0) return;

            BootAnimation animation = animations[Math.max(0, animationSelector.getSelectedItemPosition())];
            String sourceDirectory = animation.sourceDirectory;
            String resizeCMD;
            String imagesCMD;
            String foldersCMD;
            if (convertToggle.isChecked()) {
                int sourceWidth = positiveNumber(imageWidth);
                if (sourceWidth == 0) return;
                int sourceHeight = positiveNumber(imageHeight);
                if (sourceHeight == 0) return;
                foldersCMD = animation == BootAnimation.BURNING ? "" : " new/part1 new/part2";
                resizeCMD = " -resize " + sourceWidth + "x" + sourceHeight + " ";
                imagesCMD = " mkdir -p new/part0" + foldersCMD + " && echo 'Converting images...'" +
                        "&& for i in {0000..0100}; do convert" + resizeCMD + sourceDirectory + "/part0/$i.jpg new/part0/$i.jpg >/dev/null 2>&1; done; echo '[+] part0 done' " +
                        "&& if [ -d new/part1 ]; then for i in {0000..0200}; do convert" + resizeCMD + sourceDirectory + "/part1/$i.jpg new/part1/$i.jpg >/dev/null 2>&1; done; fi; echo '[+] part1 done' " +
                        "&& if [ -d new/part2 ]; then for i in {0000..0200}; do convert" + resizeCMD + sourceDirectory + "/part2/$i.jpg new/part2/$i.jpg >/dev/null 2>&1; done; fi; echo '[+] part2 done' ";
            } else {
                imagesCMD = " mkdir new && cp -r " + sourceDirectory + "/part* new/";
            }
            String finalResolution = width + "x" + height;
            run_cmd("echo -ne \"\\033]0;Building animation\\007\" && clear;cd /root/nethunter-bootanimation &&" + imagesCMD + " && cp " + sourceDirectory +
                    "/desc.txt new/ && sed -i '1s/.*/" + finalResolution + " " + frameRate + "/' new/desc.txt && sed -i 's/x/ /g' new/desc.txt && cd new && zip -0 -FSr -q /sdcard/bootanimation.zip * && cd .. && rm -r new && echo 'Done. Head back to NetHunter to install the bootanimation!' && exit");
        });

        // Install bootanimation
        Button InstallBootAnimationButton = rootView.findViewById(R.id.set_bootanimation);
        addClickListener(InstallBootAnimationButton, v -> {
            File AnimationZip = new File(NhPaths.SD_PATH + "/bootanimation.zip");
            if (AnimationZip.length() == 0)
                Toast.makeText(requireActivity().getApplicationContext(), "Bootanimation zip is not created!!", Toast.LENGTH_SHORT).show();
            else {
                String mount_path = exe.RunAsRootOutput("mount | grep \"media/bootanimation\" | awk {'print $3'}");
                if (!bootanimation_mount.isEmpty()) {
                        run_cmd_android("echo -ne \"\\033]0;Installing animation\\007\" && clear;grep ' / ' /proc/mounts | grep -qv 'rootfs' || grep -q ' /system_root ' /proc/mounts && SYSTEM=/ || SYSTEM=/system " +
                            "&& mount -o rw,remount " + mount_path + " && cp " + NhPaths.SD_PATH + "/bootanimation.zip " + ShellExecuter.shellEscape(BootanimationPath.getText().toString()) + " " +
                            "&& echo 'Done. Please reboot to check the result!' && exit");
                } else {
                    if (bootanimation_path.contains("product")) mount_path = "/product";
                    else mount_path = "$SYSTEM";
                    run_cmd_android("echo -ne \"\\033]0;Installing animation\\007\" && clear;grep ' / ' /proc/mounts | grep -qv 'rootfs' || grep -q ' /system_root ' /proc/mounts && SYSTEM=/ || SYSTEM=/system " +
                            "&& mount -o rw,remount " + mount_path + " && cp " + NhPaths.SD_PATH + "/bootanimation.zip " + ShellExecuter.shellEscape(BootanimationPath.getText().toString()) + " " +
                            "&& echo 'Done. Please reboot to check the result!' && exit");
                }
            }
        });

        CompoundButton chrootAutostart = rootView.findViewById(R.id.chroot_toogle);
        chrootAutostart.setChecked(sharedpreferences.getBoolean("chroot_autostart_enabled", true));
        chrootAutostart.setOnCheckedChangeListener((button, checked) ->
                sharedpreferences.edit().putBoolean("chroot_autostart_enabled", checked).apply());

        CompoundButton inAppTerminal = rootView.findViewById(R.id.inapp_term_toogle);
        inAppTerminal.setChecked(sharedpreferences.getBoolean("inapp_terminal_enabled", false));
        inAppTerminal.setOnCheckedChangeListener((button, checked) -> {
            sharedpreferences.edit().putBoolean("inapp_terminal_enabled", checked).apply();
            Toast.makeText(requireContext(), R.string.settings_terminal_restart, Toast.LENGTH_SHORT).show();
        });

        // Backup
        Button BackupButton = rootView.findViewById(R.id.backup);
        SimpleDateFormat sdf = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault());
        addClickListener(BackupButton, v -> {
            String currentDateandTime = sdf.format(new Date());
            exe.RunAsRoot(new String[]{"cd " + NhPaths.SD_PATH + "/nh_files && tar -czvf /sdcard/nh_files_" + currentDateandTime +".tar *"});
            Toast.makeText(requireActivity().getApplicationContext(), "Backup has been saved to /sdcard/nh_files_" + currentDateandTime , Toast.LENGTH_LONG).show();
        });

        // Restore
        final EditText RestoreFileName = rootView.findViewById(R.id.restorefilename);
        final Button RestoreFileBrowse = rootView.findViewById(R.id.restorefilebrowse);
        RestoreFileBrowse.setOnClickListener(v -> {
            Intent intent = new Intent();
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("application/x-tar");
            intent.setAction(Intent.ACTION_GET_CONTENT);
            filePickerLauncher.launch(Intent.createChooser(intent, "Select archive file"));
        });

        final Button RestoreButton = rootView.findViewById(R.id.restore);
        RestoreButton.setOnClickListener( v -> {
            String RestoreFilePath = RestoreFileName.getText().toString();
            File RestoreFile = new File(RestoreFilePath);
            if (RestoreFile.length() == 0) {
                Toast.makeText(requireActivity().getApplicationContext(), "Select a backup file to restore!", Toast.LENGTH_SHORT).show();
            } else {
                confirmAction(R.string.settings_restore_confirm_title, R.string.settings_restore_confirm_message,
                        R.string.settings_restore, () -> {
                            String archive = ShellExecuter.shellEscape(RestoreFile.getAbsolutePath());
                            String directory = ShellExecuter.shellEscape(NhPaths.SD_PATH + "/nh_files");
                            int result = exe.RunAsRootReturnValue("tar -tf " + archive + " >/dev/null"
                                    + " && rm -r " + directory + "/*"
                                    + " && tar -xf " + archive + " -C " + directory);
                            Toast.makeText(requireContext(), result == 0
                                    ? R.string.settings_restore_done : R.string.settings_restore_failed,
                                    Toast.LENGTH_SHORT).show();
                        });
            }
        });

        // Uninstall
        final Button UninstallButton = rootView.findViewById(R.id.uninstall_nh);
        File NhSystemApp = new File("/system/app/NetHunter/NetHunter.apk");
        addClickListener(UninstallButton, v -> {
            if (NhSystemApp.length() == 0) {
                Toast.makeText(requireActivity().getApplicationContext(), "NetHunter was not flashed as system app! Please remove it from Android settings.", Toast.LENGTH_LONG).show();
                return;
            }
            confirmAction(R.string.settings_uninstall_confirm_title, R.string.settings_uninstall_confirm_message,
                    R.string.settings_uninstall, () -> run_cmd_android(
                            "echo -ne \"\\033]0;Uninstalling NetHunter\\007\" && clear;grep ' / ' /proc/mounts | grep -qv 'rootfs' || grep -q ' /system_root ' /proc/mounts && SYSTEM=/ || SYSTEM=/system " +
                            "&& mount -o rw,remount $SYSTEM && rm " + NhSystemApp + " && pm clear com.offsec.nethunter && echo 'Done! Reboot your device to complete the process.'"));
        });

        // SELinux
        CheckBox SELinuxOnBoot = rootView.findViewById(R.id.selinuxonboot);
        final boolean set_selinux_permissive_on_boot = sharedpreferences.getBoolean("SELinuxOnBoot", true);
        SELinuxOnBoot.setChecked(set_selinux_permissive_on_boot);
        SELinuxOnBoot.setOnCheckedChangeListener((btn, value) -> sharedpreferences.edit().putBoolean("SELinuxOnBoot", value).apply());

        TextView SELinux = rootView.findViewById(R.id.selinux);
        final String selinux_status = exe.RunAsRootOutput("getenforce");
        SELinux.setText(selinux_status);
        final Button SELinuxButton = rootView.findViewById(R.id.selinux_toggle);
        if (selinux_status.equals("Permissive")) SELinuxButton.setText(R.string.settings_set_enforcing);
        else if (selinux_status.equals("Disabled")) {
            SELinuxButton.setText(R.string.settings_selinux_disabled);
            SELinuxButton.setEnabled(false);
        }
        else SELinuxButton.setText(R.string.settings_set_to_permissive);

        SELinuxButton.setOnClickListener( v -> {
            String selinux_status_now = exe.RunAsRootOutput("getenforce");
            if (selinux_status_now.equals("Permissive")) {
                exe.RunAsRoot(new String[]{"setenforce 1"});
                SELinuxButton.setText(R.string.settings_set_to_permissive);
                SELinux.setText(R.string.settings_enforcing);
                Toast.makeText(requireActivity().getApplicationContext(), "SElinux set to Enforcing done", Toast.LENGTH_SHORT).show();
                sharedpreferences.edit().putBoolean("SElinux", true).apply();
           } else {
                exe.RunAsRoot(new String[]{"setenforce 0"});
                SELinuxButton.setText(R.string.settings_set_to_enforcing);
                SELinux.setText(R.string.settings_permissive);
                Toast.makeText(requireActivity().getApplicationContext(), "SElinux set to Permissive done", Toast.LENGTH_SHORT).show();
                sharedpreferences.edit().putBoolean("SElinux", false).apply();
            }
        });

        TextView terminalStyle = rootView.findViewById(R.id.prompt_type);
        String currentPrompt = exe.RunAsRootOutput(NhPaths.APP_SCRIPTS_PATH
                + "/bootkali custom_cmd grep -m1 'PROMPT_ALTERNATIVE=' /root/.zshrc | cut -d = -f 2 | tail -1").trim();
        terminalStyle.setText(currentPrompt.isEmpty() ? getString(R.string.settings_status_unavailable) : currentPrompt);

        ExpandableChoiceView promptSelector = rootView.findViewById(R.id.prompt_spinner);
        for (int i = 0; i < promptSelector.getCount(); i++) {
            if (currentPrompt.equals(promptSelector.getItemAtPosition(i))) {
                promptSelector.setSelection(i);
                break;
            }
        }

        rootView.findViewById(R.id.apply_prompt).setOnClickListener(v -> {
            Object selection = promptSelector.getSelectedItem();
            if (selection == null) return;
            String prompt = selection.toString();
            exe.RunAsRootOutput(NhPaths.APP_SCRIPTS_PATH
                    + "/bootkali custom_cmd sed -i '0,/.*PROMPT_ALTERNATIVE=.*/s//PROMPT_ALTERNATIVE="
                    + prompt + "/' /root/.zshrc");
            Toast.makeText(requireContext(), R.string.settings_prompt_applied, Toast.LENGTH_SHORT).show();
            terminalStyle.setText(prompt);
        });

        return rootView;
    }

    private void playPreview(VideoView video, BootAnimation animation) {
        video.setVideoURI(Uri.parse("android.resource://" + requireContext().getPackageName()
                + "/" + animation.previewRes));
        video.start();
    }

    @Override
    public void onPause() {
        View view = getView();
        if (view != null) {
            VideoView video = view.findViewById(R.id.videoView);
            video.pause();
        }
        super.onPause();
    }

    @Override
    public void onResume() {
        super.onResume();
        View view = getView();
        if (view != null && view.findViewById(R.id.pre_view).getVisibility() == View.VISIBLE) {
            VideoView video = view.findViewById(R.id.videoView);
            video.start();
        }
    }

    @Override
    public void onDestroyView() {
        View view = getView();
        if (view != null) {
            VideoView video = view.findViewById(R.id.videoView);
            video.stopPlayback();
        }
        super.onDestroyView();
    }

    private int positiveNumber(EditText input) {
        try {
            int number = Integer.parseInt(input.getText().toString());
            if (number > 0) return number;
        } catch (NumberFormatException ignored) {
            // Empty fields and values outside the integer range are invalid.
        }
        input.requestFocus();
        input.setError(getString(R.string.settings_animation_positive_value));
        return 0;
    }

    private void stepResolution(EditText widthInput, EditText heightInput, int direction) {
        int width = positiveNumber(widthInput);
        if (width == 0) return;
        int height = positiveNumber(heightInput);
        if (height == 0) return;
        long nextWidth = width + 108L * direction;
        long nextHeight = height + 192L * direction;
        if (nextWidth <= 0 || nextHeight <= 0
                || nextWidth > Integer.MAX_VALUE || nextHeight > Integer.MAX_VALUE) return;
        widthInput.setText(Long.toString(nextWidth));
        heightInput.setText(Long.toString(nextHeight));
    }

    private final ActivityResultLauncher<Intent> filePickerLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                View view = getView();
                if (view != null && result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                    Uri archive = result.getData().getData();
                    if (archive == null || archive.getPath() == null) return;
                    EditText filename = view.findViewById(R.id.restorefilename);
                    filename.setText(archive.getPath().replace("/document/primary:", "/sdcard/"));
                }
            }
    );

    private void showAnimationTools() {
        BottomSheetDialog dialog = new BottomSheetDialog(requireContext(), R.style.ThemeOverlay_Home_BottomSheet);
        View sheet = LayoutInflater.from(dialog.getContext()).inflate(R.layout.settings_tools_bottomsheet, null);
        sheet.findViewById(R.id.settings_tools_setup).setOnClickListener(view -> {
            dialog.dismiss();
            showAnimationSetup();
        });
        sheet.findViewById(R.id.settings_tools_update).setOnClickListener(view -> {
            dialog.dismiss();
            RunUpdate();
        });
        dialog.setContentView(sheet);
        dialog.show();
    }

    private void showAnimationSetup() {
        new MaterialAlertDialogBuilder(requireContext(), R.style.ThemeOverlay_Home_Alert)
                .setTitle(R.string.settings_animation_setup)
                .setMessage(R.string.settings_animation_setup_message)
                .setNegativeButton(R.string.settings_later, null)
                .setPositiveButton(R.string.settings_animation_setup_install, (dialog, which) -> RunSetup())
                .show();
    }

    private void confirmAction(@StringRes int title, @StringRes int message,
                               @StringRes int action, Runnable onConfirm) {
        new MaterialAlertDialogBuilder(requireContext(), R.style.ThemeOverlay_Home_Alert)
                .setTitle(title)
                .setMessage(message)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(action, (dialog, which) -> onConfirm.run())
                .show();
    }

    public void RunSetup() {
        // Route through in-app TerminalFragment to save memory; fallback to NhTerm bridge if needed
        String cmd = "if [ -f /usr/bin/convert ];then echo 'Imagemagick is installed!'; else " +
                "apt update && apt install make imagemagick -y;fi; if [ -f /root/nethunter-bootanimation ];then echo 'nethunter-bootanimation is installed!'; else " +
                "git clone https://gitlab.com/kalilinux/nethunter/build-scripts/kali-nethunter-bootanimation /root/nethunter-bootanimation;fi; echo 'Everything is ready!'";
        run_cmd(cmd);
        sharedpreferences.edit().putBoolean("animation_setup_done", true).apply();
    }

    public void RunUpdate() {
        // Route through in-app TerminalFragment to save memory; fallback to NhTerm bridge if needed
        String cmd = "apt update && apt install make imagemagick -y;if [ -d /root/nethunter-bootanimation ];then cd /root/nethunter-bootanimation;git pull" +
                ";fi;";
        run_cmd(cmd);
        sharedpreferences.edit().putBoolean("animation_setup_done", true).apply();
    }

    // Helper: open TerminalFragment with an initial command; if not possible, fallback to legacy bridge
    private void run_cmd_inapp(@NonNull String cmd) {
        Activity act = getActivity();
        try {
            if (act instanceof AppCompatActivity) {
                AppCompatActivity app = (AppCompatActivity) act;
                TerminalFragment tf = TerminalFragment.newInstanceWithCommand(R.id.terminal_item, cmd);
                app.getSupportFragmentManager()
                        .beginTransaction()
                        .replace(R.id.container, tf)
                        .addToBackStack(null)
                        .commitAllowingStateLoss();
                return;
            }
        } catch (Throwable t) {
            Log.d(TAG, "openTerminalWithCommand fallback due to: " + t.getMessage());
        }
        // Fallback to previous behavior using NhTerm bridge
        run_cmd(cmd);
    }

    private void addClickListener(Button _button, View.OnClickListener onClickListener) {
        _button.setOnClickListener(onClickListener);
    }

    ////
    // Bridge side functions
    ////

    public void run_cmd(String cmd) {
        @SuppressLint("SdCardPath") Intent intent = Bridge.createExecuteIntent("/data/data/com.offsec.nhterm/files/usr/bin/kali", cmd);
        activity.startActivity(intent);
    }

    public void run_cmd_android(String cmd) {
        @SuppressLint("SdCardPath") Intent intent = Bridge.createExecuteIntent("/data/data/com.offsec.nhterm/files/usr/bin/android-su", cmd);
        activity.startActivity(intent);
    }
}
