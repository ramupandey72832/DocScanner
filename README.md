# Scanner App

A comprehensive Android application for scanning, processing, and managing documents. This app leverages OpenCV for advanced image processing, Room for persistent data storage, and modern Android development practices like MVVM architecture and View Binding.

## Features

*   **Document Capture & Import:** Import images from the gallery for processing.
*   **Perspective Cropping:** Precise document area selection using a custom quadrilateral crop overlay and OpenCV's perspective transformation.
*   **Image Enhancement:** Apply specialized filters including:
    *   **Photo:** Enhances details and colors.
    *   **Docs:** Optimizes text for readability using adaptive thresholding.
    *   **Clear:** Cleans up noise and improves contrast.
    *   **B&W:** High-contrast black and white mode.
*   **Document Management:**
    *   Organize scans into multi-page documents.
    *   Rename and delete documents.
    *   Automatic thumbnail generation.
*   **PDF Generation:** Convert scanned documents into high-quality PDFs with A4 scaling and transparency flattening (to prevent black pages).
*   **Export & Sharing:** Save PDFs to public storage or share them via the system share sheet.

## Project Structure

### Architecture
The project follows the **MVVM (Model-View-ViewModel)** architectural pattern to ensure a clean separation of concerns and testability.

### Core Components

#### Activities
*   **`MainActivity`**: The entry point, displaying a list of all scanned documents.
*   **`CropActivity`**: Handles the document boundary selection logic.
*   **`EditImageActivity`**: Provides image enhancement filters, rotation, and final processing.
*   **`DocumentDetailActivity`**: Manages pages within a document and handles PDF exportation.
*   **`PageViewerActivity`**: Full-screen view for individual scanned pages.

#### ViewModels
*   **`MainViewModel`**: Observes document changes and provides data to the main screen.
*   **`CropViewModel`**: Manages state and background processing for the cropping operation.
*   **`EditImageViewModel`**: Handles filter application and document persistence logic.
*   **`DocumentViewModel`**: Manages page lists and PDF generation tasks for specific documents.

#### Data Layer (Persistence & Repositories)
*   **`ScannerDatabase`**: Room database configuration for `DocumentEntity` and `PageEntity`.
*   **`DocumentDao` / `PageDao`**: Data Access Objects for CRUD operations.
*   **`ScannerRepository`**: High-level repository coordinating database and PDF tasks.
*   **`ImageProcessorRepository`**: Handles OpenCV-based image filtering and file I/O.
*   **`CropRepository`**: Specialized repository for perspective transformation logic.

#### Utils
*   **`DocumentActionsHelper`**: Utility for sharing, PDF conversion, and UI dialogs.
*   **`DocumentNameHelper`**: Logic for generating unique document names.

#### Custom Views & Adapters
*   **`CropOverlayView`**: A custom `View` for draggable quadrilateral selection.
*   **`DocumentAdapter` / `PageAdapter`**: Efficiently bind data lists to `RecyclerView` components.

## Technical Details

*   **OpenCV Integration**: Uses OpenCV for `warpPerspective`, `adaptiveThreshold`, and `bilateralFilter`.
*   **Room Persistence**: Stores document metadata and page image URIs with `CASCADE` delete support.
*   **Threading**: Background tasks are handled via `ExecutorService` to keep the UI responsive.
*   **View Binding**: Safe and efficient access to UI components.

## Getting Started

1.  Clone the repository.
2.  Open in Android Studio.
3.  Ensure OpenCV is correctly configured in the project.
4.  Build and run on an Android device or emulator.
