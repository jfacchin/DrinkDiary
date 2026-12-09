package com.example.drinkdiary

import android.widget.TextView
import android.os.Bundle
import android.view.View
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import android.widget.Spinner
import android.widget.Button
import android.widget.EditText
import com.google.android.material.chip.ChipGroup
import com.google.android.material.chip.Chip
import android.widget.Toast
import com.example.drinkdiary.data.Drink
import android.widget.ArrayAdapter
import android.content.Intent
import android.widget.Switch
import android.net.Uri
import android.widget.ImageView
import androidx.activity.result.contract.ActivityResultContracts
import java.io.File
import java.io.IOException
import java.util.Locale
import java.util.UUID
import android.content.ActivityNotFoundException
import android.hardware.camera2.CameraManager
import androidx.core.content.FileProvider

// the form for adding a new drink or editing a saved one
class AddDrinkActivity : AppCompatActivity() {

    // the photo picked for this drink, kept here so it survives screen rotation
    private var selectedPhotoUri: Uri? = null

    // file the camera is saving into while the camera app is open
    private var cameraPhotoFile: File? = null

    // remember the photo and camera file if android rebuilds the screen
    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString("selected_photo_uri", selectedPhotoUri?.toString())
        outState.putString("camera_photo_path", cameraPhotoFile?.path)
    }

    // true if the device has at least one camera that actually works right now
    private fun hasWorkingCamera(): Boolean {
        return try {
            val cameraManager = getSystemService(CAMERA_SERVICE) as CameraManager
            cameraManager.cameraIdList.isNotEmpty()
        } catch (e: Exception) {
            false
        }
    }

    // folder inside the app where every drink photo is saved
    private fun photoFolder(): File {
        val folder = File(filesDir, "drinkPhotos")
        if (!folder.exists()) folder.mkdirs()
        return folder
    }

    // copies a picked photo into our own folder and returns the copy, or null if it failed
    private fun copyPhotoToStorage(sourceUri: Uri): Uri? {
        return try {
            // random filename so photos never overwrite each other
            val dst = File(photoFolder(), "drink_${UUID.randomUUID()}")
            val input = contentResolver.openInputStream(sourceUri)
                ?: return null
            input.use {source ->
                dst.outputStream().use { output ->
                    source.copyTo(output)
                }
            }
            // make it smaller and upright, give up if it isn't really an image
            if (!PhotoUtils.shrinkAndRotate(dst)) {
                dst.delete()
                return null
            }
            Uri.fromFile(dst)
        } catch (e: IOException){
            e.printStackTrace()
            null
        } catch (e: SecurityException){
            e.printStackTrace()
            null
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_add_drink)
        // keep the form out from under the status bar and navigation bar
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
        val drink_typeSpinner = findViewById<Spinner>(R.id.drink_type)
        // populating the spinner selections via TYPES from the data layer
        val drinkTypeAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            Drink.TYPES
        )
        drinkTypeAdapter.setDropDownViewResource(
           android.R.layout.simple_spinner_dropdown_item
        )
        drink_typeSpinner.adapter = drinkTypeAdapter

        val drinkPhoto = findViewById<ImageView>(R.id.imageDrinkPhoto)
        val uploadPhotoBtn = findViewById<Button>(R.id.uploadButton)
        val takePhotoBtn = findViewById<Button>(R.id.takePhotoButton)
        val drink_NameInput = findViewById<EditText>(R.id.editTextDrinkName)
        val cafe_Name = findViewById<EditText>(R.id.editTextCafe)
        val price_Input = findViewById<EditText>(R.id.editTextPrice)
        val save_Button = findViewById<Button>(R.id.buttonSaveDrink)
        val cancel_Button = findViewById<Button>(R.id.buttonCancel)
        val notes_Input = findViewById<EditText>(R.id.editTextNotes)
        val allergen_Group = findViewById<ChipGroup>(R.id.allergenGroup)
        val drink_rating = findViewById<EditText>(R.id.editTextRating)
        val switchSelection = findViewById<Switch>(R.id.woaSwitch)
        // true when the form was opened from the edit button on the details screen
        val editMode = intent.getBooleanExtra("editMode", false)

        // populating chips from ALLERGENS via the data layer
        Drink.ALLERGENS.forEach { allergen ->
            val chip = Chip(this)
            chip.text = allergen
            chip.isCheckable = true
            chip.id = View.generateViewId()
            allergen_Group.addView(chip)
        }

        // shows a photo in the preview box and remembers it for saving
        fun showPhoto(photoUri: Uri) {
            selectedPhotoUri = photoUri
            // fill the whole box instead of the small icon size
            drinkPhoto.setPadding(0, 0, 0, 0)
            drinkPhoto.scaleType = ImageView.ScaleType.CENTER_CROP
            drinkPhoto.setImageURI(photoUri)
            uploadPhotoBtn.text = "Change Photo?"
        }

        // put the photo back after the screen rotates
        savedInstanceState?.getString("selected_photo_uri")?.let { showPhoto(Uri.parse(it)) }
        cameraPhotoFile = savedInstanceState?.getString("camera_photo_path")?.let { File(it) }

        // opens the camera, it saves the new photo straight into our app's folder
        val takePhoto = registerForActivityResult(ActivityResultContracts.TakePicture()) { saved ->
            val file = cameraPhotoFile
            cameraPhotoFile = null
            if (saved && file != null && file.length() > 0 && PhotoUtils.shrinkAndRotate(file)) {
                showPhoto(Uri.fromFile(file))
            } else {
                // user backed out of the camera, clean up the empty file
                file?.delete()
            }
        }

        takePhotoBtn.setOnClickListener {
            // stop here if the device has no working camera, opening the camera app would crash and lose the form
            if (!hasWorkingCamera()) {
                Toast.makeText(this, "No camera on this device, try Upload instead", Toast.LENGTH_LONG).show()
                return@setOnClickListener
            }
            // new file for this photo, then hand the camera a safe link to it
            val file = File(photoFolder(), "drink_${UUID.randomUUID()}.jpg")
            cameraPhotoFile = file
            val cameraUri = FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
            try {
                takePhoto.launch(cameraUri)
            } catch (e: ActivityNotFoundException) {
                // no camera app on this device
                cameraPhotoFile = null
                Toast.makeText(this, "No camera found on this device", Toast.LENGTH_SHORT).show()
            }
        }

        // opens the phone's file browser so you can pick from any folder (downloads, screenshots, drive)
        val choosePhoto = registerForActivityResult(ActivityResultContracts.OpenDocument()
        ) { uri ->
            if (uri != null) {

                val lclUri = copyPhotoToStorage(uri)
                if (lclUri != null) {
                    // save our own copy, the picker link stops working after the app closes
                    showPhoto(lclUri)
                } else {
                    // let the user know instead of failing silently
                    Toast.makeText(this, "Couldn't load that photo, try another one", Toast.LENGTH_SHORT).show()
                }
            }
        }

        // upload button only opens the picker, the photo is shown in choosePhoto above
        uploadPhotoBtn.setOnClickListener {
            // only show image files
            choosePhoto.launch(arrayOf("image/*"))
        }

        // fill in the saved drink when editing. skipped after a rotation since the fields keep their text
        if (editMode && savedInstanceState == null) {
            val savedUri = intent.getStringExtra("photo_uri")
            if (savedUri != null) {
                showPhoto(Uri.parse(savedUri))
            }

            drink_NameInput.setText(intent.getStringExtra("drink_NameInput"))
            cafe_Name.setText(intent.getStringExtra("cafe_name"))
            // always two decimals, so 5.5 shows as 5.50
            price_Input.setText(
                String.format(Locale.US, "%.2f", intent.getDoubleExtra("price_Input", 0.0))
            )
            drink_rating.setText(
                intent.getIntExtra("drink_rating", 0).toString()
            )
            notes_Input.setText(intent.getStringExtra("notes_Input"))

            switchSelection.isChecked =
                intent.getBooleanExtra("switchSelection", false)

            // pick the saved drink type in the spinner
            val savedType = intent.getStringExtra("drink_typeSpinner")
            val typePosition = Drink.TYPES.indexOf(savedType)

            if (typePosition >= 0) {
                drink_typeSpinner.setSelection(typePosition)
            }

            // check the chips for the saved allergens
            val savedAllergens =
                intent.getStringArrayListExtra("allergen_Group")
                    ?: arrayListOf<String>()

            for (i in 0 until allergen_Group.childCount) {
                val chip = allergen_Group.getChildAt(i) as Chip
                chip.isChecked = chip.text.toString() in savedAllergens
            }
        }

        // edit mode uses the same form, just with a different title and button
        if (editMode) {
            findViewById<TextView>(R.id.formTitle).text = "Edit Drink"
            save_Button.text = "Save Changes"
        }

        // cancel closes the form without saving anything
        cancel_Button.setOnClickListener {
            setResult(RESULT_CANCELED)
            finish()
        }

        save_Button.setOnClickListener {
            // all input checks for add drink form, stops at the first field that's missing
            if (isSelectionEmpty(drink_NameInput)) {
                drink_NameInput.error = "Please enter a drink name!"
                return@setOnClickListener
            }
            if (isSelectionEmpty(cafe_Name)){
                cafe_Name.error = "Please enter shop name!"
                return@setOnClickListener
            }
            if(isSelectionEmpty(price_Input)){
                price_Input.error = "Please input drink price!"
                return@setOnClickListener
            }

            if(isSelectionEmpty(drink_rating)){
                drink_rating.error = "Please input your rating!"
                return@setOnClickListener
            }

            // collecting all the input from the user to send over to main activity
            val drinkName = drink_NameInput.text.toString().trim()
            val cafeName = cafe_Name.text.toString().trim()
            val price = price_Input.text.toString().toDoubleOrNull()
            val drinkSelection = drink_typeSpinner.selectedItem.toString()
            val rating = drink_rating.text.toString().toIntOrNull()
            val notes = notes_Input.text.toString().trim()
            val selectedAllergens = allergen_Group.checkedChipIds.map { id ->
                findViewById<Chip>(id).text.toString()
            }
            val woa = switchSelection.isChecked

            // rating has to be 1 to 5 and price has to be a real number above 0
            if (rating == null || rating !in 1..5){
                drink_rating.error = "Please enter a value 1-5!"
                return@setOnClickListener
            }
            if (price == null || price <= 0) {
                price_Input.error = "Please enter a valid price!"
                return@setOnClickListener
            }

            // pack the drink into an intent and send it back to whichever screen opened the form
            val selectionsIntent = Intent()
            selectionsIntent.putExtra("drink_NameInput",drinkName)
            selectionsIntent.putExtra("photo_uri", selectedPhotoUri?.toString())
            selectionsIntent.putExtra("cafe_name", cafeName)
            selectionsIntent.putExtra("price_Input", price)
            selectionsIntent.putExtra("drink_typeSpinner",drinkSelection)
            selectionsIntent.putExtra("drink_rating",rating)
            selectionsIntent.putExtra("notes_Input", notes)
            selectionsIntent.putExtra("switchSelection",woa)
            selectionsIntent.putStringArrayListExtra(
                "allergen_Group",
                ArrayList(selectedAllergens)
            )

            setResult(RESULT_OK, selectionsIntent)
            finish()
        }
    }

    // helper function for input checks, true if the field is empty or only spaces
    private fun isSelectionEmpty(input: EditText): Boolean {
        return input.text.toString().trim().isEmpty()
    }
}
