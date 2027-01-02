package org.clairsante.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import java.io.ByteArrayOutputStream
import java.io.File

private const val LONGEST_SIDE = 1600

private fun camera(context: Context) = File(context.cacheDir, "camera/shot.jpg")

/** A smaller JPEG copy, small enough to keep inside the encrypted database. */
private fun shrink(context: Context, uri: Uri): ByteArray? = runCatching {
    val full = if (Build.VERSION.SDK_INT >= 28) {
        // Also turns the picture the right way up.
        ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { decoder, info, _ ->
            val longest = maxOf(info.size.width, info.size.height)
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            if (longest > LONGEST_SIDE) decoder.setTargetSampleSize((longest + LONGEST_SIDE - 1) / LONGEST_SIDE)
        }
    } else {
        context.contentResolver.openInputStream(uri)!!.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = 4 })!!
        }
    }
    ByteArrayOutputStream().also { full.compress(Bitmap.CompressFormat.JPEG, 80, it) }.toByteArray()
}.getOrNull()

/** Buttons to add a picture to the visit on screen. */
@Composable
fun AddPhoto(visit: VisitViewModel) {
    val context = LocalContext.current
    val take = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { taken ->
        val file = camera(context)
        if (taken) shrink(context, Uri.fromFile(file))?.let(visit::addPhoto)
        visit.cameraClosed()
        // The unencrypted copy does not stay.
        file.delete()
    }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let { shrink(context, it) }?.let(visit::addPhoto)
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(
            onClick = {
                val file = camera(context).apply { parentFile?.mkdirs() }
                visit.cameraOpening()
                runCatching { take.launch(FileProvider.getUriForFile(context, "${context.packageName}.reports", file)) }
            },
        ) { Text(stringResource(R.string.add_photo)) }
        TextButton(
            onClick = {
                visit.expectReturn()
                pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
        ) { Text(stringResource(R.string.pick_photo)) }
    }
}

@Composable
fun Photo(visit: VisitViewModel, id: Long, onRemove: (() -> Unit)? = null) {
    val image = remember(id) {
        visit.photo(id)?.let { BitmapFactory.decodeByteArray(it, 0, it.size) }?.asImageBitmap()
    } ?: return
    Image(image, stringResource(R.string.photos), Modifier.fillMaxWidth().height(220.dp), contentScale = ContentScale.Fit)
    onRemove?.let { TextButton(onClick = it) { Text(stringResource(R.string.delete)) } }
}
