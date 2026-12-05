# How to publish the app (5 minutes, no coding)

You only need this page if you want the APK downloadable from its own clean repo.
Once done, the public link shows the app and nothing else.

## 1. Create the public repo
1. Go to https://github.com/new
2. Name: **TactiCode**
3. Visibility: **Public**
4. Do **not** tick "Add a README file" (we already have one)
5. Create repository

## 2. Upload the download page
1. On the new repo, click **uploading an existing file**
2. Drag in everything from this folder **except** this file and the `app/` folder:
   - `README.md`
   - the `screenshots/` folder
3. Commit changes

## 3. Publish the APK as a Release
1. Click **Releases** (right sidebar) -> **Draft a new release**
2. **Choose a tag** -> type `v1.0.0` -> "Create new tag"
3. Release title: `TactiCode 1.0.0`
4. In the description, paste:

   ```
   TactiCode 1.0.0 — tactile Morse code communication for Android.

   Tap. Feel. Communicate.
   ```

5. Drag your `app-debug.apk` into the **"Attach binaries"** box
6. Click **Publish release**

## 4. Make the source repo private (do this LAST, it breaks the old link)
1. Go to https://github.com/owenwogu-ryomen/Biosynex_Tacticode/settings
2. Scroll to **Danger Zone** -> **Change repository visibility** -> **Make private**
3. Type the repo name to confirm

> Do this only after step 3 is done. Making it private hides the old `latest-apk`
> release download link, which is exactly the point — the new link is the one to share.

## Your shareable link after this
`https://github.com/owenwogu-ryomen/TactiCode/releases/latest`

That link always points at the newest APK, so you can share it once and never change it.
