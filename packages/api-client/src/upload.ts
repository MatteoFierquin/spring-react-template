import { confirmMediaUpload, prepareMediaUpload } from "./generated/endpoints"
import type { Media } from "./generated/model"

export interface MediaTarget {
  /** Owner type registered on the API (`MediaOwnerResolver`), e.g. `note`. */
  ownerType: string
  ownerId: string
  /** Collection declared by the owner (`MediaRules`), e.g. `cover`. */
  collection: string
}

/**
 * Presigned upload: ask the API for a URL, PUT the file straight to S3, then confirm.
 * The file never transits through the API; type and size are checked twice (declared, then actual).
 */
export async function uploadMedia(
  target: MediaTarget,
  file: Blob,
  options: { contentType?: string; fileName?: string } = {},
): Promise<Media> {
  const contentType = options.contentType || file.type || "application/octet-stream"
  const pending = await prepareMediaUpload({
    ...target,
    contentType,
    size: file.size,
    fileName: options.fileName,
  })
  const put = await fetch(pending.uploadUrl, {
    method: pending.method,
    headers: pending.headers,
    body: file,
  })
  if (!put.ok) throw new Error(`Upload failed (${put.status})`)
  return confirmMediaUpload(pending.mediaId)
}
