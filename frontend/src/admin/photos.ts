/** Everything a product picture can be while the form is open. */
export interface Photo { key: string; url: string; file?: File }

/** The drawings that came with the shop. They leave as soon as a real photo is added. */
export const isPlaceholder = (p: Photo) => !p.file && p.url.startsWith('/images/')

/** The backend reads JPEG and PNG. Other pictures that this browser can open, such as WebP, become a JPEG first. */
export async function readPhoto(file: File): Promise<Photo> {
  const bitmap = await createImageBitmap(file)
  let usable = file
  if (file.type !== 'image/jpeg' && file.type !== 'image/png') {
    const canvas = document.createElement('canvas')
    canvas.width = bitmap.width
    canvas.height = bitmap.height
    const context = canvas.getContext('2d')!
    context.fillStyle = '#fff'
    context.fillRect(0, 0, canvas.width, canvas.height)
    context.drawImage(bitmap, 0, 0)
    const blob = await new Promise<Blob | null>((done) => canvas.toBlob(done, 'image/jpeg', 0.95))
    if (!blob) throw new Error('This picture could not be converted')
    usable = new File([blob], 'photo.jpg', { type: 'image/jpeg' })
  }
  bitmap.close()
  const url = URL.createObjectURL(usable)
  return { key: url, url, file: usable }
}
