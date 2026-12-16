package pl.warstwa.app.ui.inventory;

import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.FileProvider;
import androidx.core.os.BundleCompat;
import androidx.recyclerview.widget.GridLayoutManager;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.io.File;
import java.io.IOException;
import java.util.List;

import pl.warstwa.app.R;
import pl.warstwa.app.databinding.FragmentProductPhotosBinding;
import pl.warstwa.app.ui.common.BaseFragment;

/**
 * Zdjęcia produktu do sklepu WWW: zrobione aparatem albo wybrane z galerii telefonu.
 * Aplikacja nie potrzebuje uprawnień do aparatu ani do całej galerii: zdjęcie robi aplikacja aparatu,
 * a systemowy wybór zdjęć udostępnia tylko to jedno, które wskaże pracownik.
 */
public final class ProductPhotosFragment extends BaseFragment<FragmentProductPhotosBinding> {

    private static final String ARG_PRODUCT_ID = "productId";
    private static final String ARG_PRODUCT_NAME = "productName";
    private static final String STATE_CAMERA_URI = "cameraUri";
    private static final int COLUMNS = 3;

    private ProductPhotosViewModel viewModel;
    private Uri cameraUri;

    private final ActivityResultLauncher<PickVisualMediaRequest> pickPhoto =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> {
                if (uri != null) {
                    viewModel.upload(uri);
                }
            });

    private final ActivityResultLauncher<Uri> takePhoto =
            registerForActivityResult(new ActivityResultContracts.TakePicture(), saved -> {
                if (Boolean.TRUE.equals(saved) && cameraUri != null) {
                    viewModel.upload(cameraUri);
                }
            });

    public static ProductPhotosFragment newInstance(long productId, String productName) {
        Bundle arguments = new Bundle();
        arguments.putLong(ARG_PRODUCT_ID, productId);
        arguments.putString(ARG_PRODUCT_NAME, productName);
        ProductPhotosFragment fragment = new ProductPhotosFragment();
        fragment.setArguments(arguments);
        return fragment;
    }

    @Override
    protected FragmentProductPhotosBinding inflate(LayoutInflater inflater, ViewGroup container) {
        return FragmentProductPhotosBinding.inflate(inflater, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        if (savedInstanceState != null) {
            cameraUri = BundleCompat.getParcelable(savedInstanceState, STATE_CAMERA_URI, Uri.class);
        }
        viewModel = viewModel(ProductPhotosViewModel.class);
        binding().textPhotosTitle.setText(getString(R.string.photos_title, requireArguments().getString(ARG_PRODUCT_NAME)));

        PhotoAdapter adapter = new PhotoAdapter(viewModel::thumbnail, this::showPhotoActions);
        setUpList(binding().list, adapter, R.string.photos_empty, viewModel, viewModel::refresh);
        binding().list.recycler.setLayoutManager(new GridLayoutManager(requireContext(), COLUMNS));
        viewModel.photos().observe(getViewLifecycleOwner(), photos -> {
            adapter.submitList(photos);
            showEmpty(binding().list, photos.isEmpty());
        });

        binding().buttonCamera.setOnClickListener(button -> openCamera());
        binding().buttonGallery.setOnClickListener(button -> pickPhoto.launch(new PickVisualMediaRequest.Builder()
                .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                .build()));
        viewModel.load(requireArguments().getLong(ARG_PRODUCT_ID));
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putParcelable(STATE_CAMERA_URI, cameraUri);
    }

    /** Zdjęcie z aparatu trafia do prywatnego katalogu podręcznego aplikacji, nie do galerii telefonu. */
    private void openCamera() {
        try {
            File directory = new File(requireContext().getCacheDir(), "photos");
            if (!directory.isDirectory() && !directory.mkdirs()) {
                throw new IOException("Brak miejsca na zdjęcie");
            }
            File file = File.createTempFile("produkt-", ".jpg", directory);
            cameraUri = FileProvider.getUriForFile(requireContext(), requireContext().getPackageName() + ".photos", file);
            takePhoto.launch(cameraUri);
        } catch (IOException | IllegalArgumentException e) {
            showMessage(getString(R.string.photos_camera_failed));
        }
    }

    private void showPhotoActions(long imageId) {
        List<Long> photos = viewModel.photos().getValue();
        boolean isMain = photos != null && !photos.isEmpty() && photos.get(0) == imageId;
        MaterialAlertDialogBuilder dialog = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(isMain ? R.string.photos_main_photo : R.string.photos_photo)
                .setNegativeButton(R.string.photos_delete, (d, w) -> confirmDelete(imageId))
                .setNeutralButton(R.string.form_cancel, null);
        if (!isMain) {
            dialog.setPositiveButton(R.string.photos_make_main, (d, w) -> viewModel.makeMain(imageId));
        }
        dialog.show();
    }

    private void confirmDelete(long imageId) {
        new MaterialAlertDialogBuilder(requireContext())
                .setMessage(R.string.photos_delete_confirm)
                .setPositiveButton(R.string.photos_delete, (d, w) -> viewModel.remove(imageId))
                .setNegativeButton(R.string.form_cancel, null)
                .show();
    }
}
